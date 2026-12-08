package com.ruoyi.user.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.user.domain.AdConfig;

/**
 * 广告配置版本服务。
 *
 * @author edu
 */
public interface IAdConfigService
{
    /** 当前草稿；没有则从已发布版本复制一份 */
    AdConfig getDraft();

    /** 当前已发布版本 */
    AdConfig getPublished();

    /** 全部版本，按版本倒序 */
    List<AdConfig> selectHistory();

    /** 保存草稿 */
    void saveDraft(AdConfig config, String user);

    /** 发布草稿，并自动生成下一版草稿 */
    void publish(String user);

    /** 回滚到指定历史版本：复制内容后作为新版本发布 */
    void rollback(Long configId, String user);

    /** 组装客户端公开配置 */
    Map<String, Object> buildPublicConfig(String scene);

    /**
     * 领奖规则：从 video_feed_reward 的 policy 读取积分、每日上限、最小观看秒数。
     * 配置缺失时返回旧版默认值 10 / 3 / 15。
     */
    Map<String, Integer> getRewardPolicy();
}
