package com.ruoyi.common.agent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 社区帖子索引重建触发器
 *
 * 帖子发布、审核通过、被举报下架、被删除后，通知 Python 智能体重建社区问答的向量索引。
 *
 * 三条纪律：
 *   1. 异步：单独一条守护线程发请求，发帖/审核请求不等它；失败只记日志，绝不影响业务事务。
 *   2. 节流：普通变更 5 分钟最多重建一次，窗口内的多次触发合并为一次尾部重建；
 *      下架/删除传 immediate=true 立即重建，因为违规内容多留一分钟都不合适。
 *   3. 事务后触发：在事务提交后再发请求，否则智能体可能读到未提交的旧数据，重建出空索引。
 *
 * 放在 ruoyi-common 是因为 learning-community 和 learning-interation 都依赖它，
 * 放在 admin 层会形成模块反向依赖。
 *
 * @author edu
 */
@Component
public class CommunityIndexTrigger
{
    private static final Logger log = LoggerFactory.getLogger(CommunityIndexTrigger.class);

    /** 普通变更的重建窗口 */
    private static final long WINDOW_MS = 5 * 60 * 1000L;

    /** 失败退避：30s、90s、180s，三次都失败就等下一次触发或智能体侧巡检兜底 */
    private static final long[] BACKOFF_SECONDS = { 30L, 90L, 180L };

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable ->
    {
        Thread thread = new Thread(runnable, "community-index-trigger");
        thread.setDaemon(true);
        return thread;
    });

    private final HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private final String baseUrl;

    private final String internalToken;

    /** 上次成功重建的时间戳；0 表示本次进程内还没成功过 */
    private long lastSuccessAt = 0L;

    /** 队列里是否已经排了一个任务，用于合并窗口内的多次触发 */
    private boolean scheduled = false;

    /** 连续失败次数，用于退避 */
    private int failures = 0;

    public CommunityIndexTrigger(@Value("${agent.base-url:http://127.0.0.1:8100}") String baseUrl,
                                 @Value("${agent.internal-token:}") String internalToken)
    {
        this.baseUrl = baseUrl;
        this.internalToken = internalToken;
    }

    /**
     * 请求重建社区索引
     *
     * @param immediate true=不等节流立刻重建（下架、删除、举报成立）；false=5 分钟窗口内合并
     */
    public void request(boolean immediate)
    {
        if (TransactionSynchronizationManager.isSynchronizationActive())
        {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
            {
                @Override
                public void afterCommit()
                {
                    enqueue(immediate);
                }
            });
            return;
        }
        enqueue(immediate);
    }

    private void enqueue(boolean immediate)
    {
        synchronized (this)
        {
            if (scheduled)
            {
                // 已有一个任务在排队：窗口内的重复触发直接合并掉
                return;
            }
            long now = System.currentTimeMillis();
            long delay = 0L;
            if (!immediate && lastSuccessAt > 0 && now - lastSuccessAt < WINDOW_MS)
            {
                delay = lastSuccessAt + WINDOW_MS - now;
            }
            scheduled = true;
            executor.schedule(this::runOnce, delay, TimeUnit.MILLISECONDS);
        }
    }

    private void runOnce()
    {
        synchronized (this)
        {
            scheduled = false;
        }
        try
        {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/internal/community/ingest"))
                    .timeout(Duration.ofSeconds(180))
                    .header("content-type", "application/json")
                    .header("x-internal-token", internalToken == null ? "" : internalToken)
                    .POST(HttpRequest.BodyPublishers.ofString("{}", StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 400)
            {
                throw new IllegalStateException("HTTP " + response.statusCode() + " " + response.body());
            }
            synchronized (this)
            {
                lastSuccessAt = System.currentTimeMillis();
                failures = 0;
            }
            log.info("社区索引重建完成: {}", response.body());
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            log.warn("社区索引重建被中断");
        }
        catch (Exception e)
        {
            int attempt;
            synchronized (this)
            {
                attempt = failures;
                failures++;
            }
            if (attempt < BACKOFF_SECONDS.length)
            {
                long delay = BACKOFF_SECONDS[attempt];
                log.warn("社区索引重建失败（第 {} 次），{} 秒后重试: {}", attempt + 1, delay, e.toString());
                synchronized (this)
                {
                    if (!scheduled)
                    {
                        scheduled = true;
                        executor.schedule(this::runOnce, delay, TimeUnit.SECONDS);
                    }
                }
            }
            else
            {
                synchronized (this)
                {
                    failures = 0;
                }
                log.error("社区索引重建连续失败，等下一次触发或智能体侧巡检兜底", e);
            }
        }
    }
}
