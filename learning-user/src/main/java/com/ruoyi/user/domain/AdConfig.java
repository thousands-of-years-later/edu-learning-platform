package com.ruoyi.user.domain;

import java.util.Date;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 广告配置版本 learning_ad_config。
 *
 * 每次发布生成一个新的版本行，历史版本保留用于回滚。
 * global_json / rollout_json 存原始 JSON，页面用扁平字段编辑。
 *
 * @author edu
 */
public class AdConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 配置ID */
    private Long configId;

    /** 单调递增版本号 */
    private Integer version;

    /** DRAFT 草稿 / PUBLISHED 已发布 / ARCHIVED 历史 */
    private String status;

    /** 配置结构版本 */
    private Integer schemaVersion;

    /** 客户端缓存秒数 */
    private Integer ttlSeconds;

    /** 全局开关与频控 JSON */
    private String globalJson;

    /** 灰度条件 JSON */
    private String rolloutJson;

    /** 发布人 */
    private String publishBy;

    /** 发布时间 */
    private Date publishTime;

    /** 全局开关 */
    private Boolean globalEnabled;

    /** 自动播放总开关 */
    private Boolean autoPlayEnabled;

    /** 两次广告最小间隔秒数 */
    private Integer minIntervalSeconds;

    /** 单次会话最多展示数 */
    private Integer maxPerSession;

    /** 每日最多展示数 */
    private Integer maxPerDay;

    /** 最低 App 版本 */
    private String minAppVersion;

    /** 最高 App 版本 */
    private String maxAppVersion;

    /** 渠道号 */
    private String channel;

    /** 灰度百分比 */
    private Integer percent;

    public Long getConfigId()
    {
        return configId;
    }

    public void setConfigId(Long configId)
    {
        this.configId = configId;
    }

    public Integer getVersion()
    {
        return version;
    }

    public void setVersion(Integer version)
    {
        this.version = version;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Integer getSchemaVersion()
    {
        return schemaVersion;
    }

    public void setSchemaVersion(Integer schemaVersion)
    {
        this.schemaVersion = schemaVersion;
    }

    public Integer getTtlSeconds()
    {
        return ttlSeconds;
    }

    public void setTtlSeconds(Integer ttlSeconds)
    {
        this.ttlSeconds = ttlSeconds;
    }

    public String getGlobalJson()
    {
        return globalJson;
    }

    public void setGlobalJson(String globalJson)
    {
        this.globalJson = globalJson;
    }

    public String getRolloutJson()
    {
        return rolloutJson;
    }

    public void setRolloutJson(String rolloutJson)
    {
        this.rolloutJson = rolloutJson;
    }

    public String getPublishBy()
    {
        return publishBy;
    }

    public void setPublishBy(String publishBy)
    {
        this.publishBy = publishBy;
    }

    public Date getPublishTime()
    {
        return publishTime;
    }

    public void setPublishTime(Date publishTime)
    {
        this.publishTime = publishTime;
    }

    public Boolean getGlobalEnabled()
    {
        return globalEnabled;
    }

    public void setGlobalEnabled(Boolean globalEnabled)
    {
        this.globalEnabled = globalEnabled;
    }

    public Boolean getAutoPlayEnabled()
    {
        return autoPlayEnabled;
    }

    public void setAutoPlayEnabled(Boolean autoPlayEnabled)
    {
        this.autoPlayEnabled = autoPlayEnabled;
    }

    public Integer getMinIntervalSeconds()
    {
        return minIntervalSeconds;
    }

    public void setMinIntervalSeconds(Integer minIntervalSeconds)
    {
        this.minIntervalSeconds = minIntervalSeconds;
    }

    public Integer getMaxPerSession()
    {
        return maxPerSession;
    }

    public void setMaxPerSession(Integer maxPerSession)
    {
        this.maxPerSession = maxPerSession;
    }

    public Integer getMaxPerDay()
    {
        return maxPerDay;
    }

    public void setMaxPerDay(Integer maxPerDay)
    {
        this.maxPerDay = maxPerDay;
    }

    public String getMinAppVersion()
    {
        return minAppVersion;
    }

    public void setMinAppVersion(String minAppVersion)
    {
        this.minAppVersion = minAppVersion;
    }

    public String getMaxAppVersion()
    {
        return maxAppVersion;
    }

    public void setMaxAppVersion(String maxAppVersion)
    {
        this.maxAppVersion = maxAppVersion;
    }

    public String getChannel()
    {
        return channel;
    }

    public void setChannel(String channel)
    {
        this.channel = channel;
    }

    public Integer getPercent()
    {
        return percent;
    }

    public void setPercent(Integer percent)
    {
        this.percent = percent;
    }
}
