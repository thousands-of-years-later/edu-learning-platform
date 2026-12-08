package com.ruoyi.user.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.user.domain.AdConfig;
import com.ruoyi.user.domain.AdSlot;
import com.ruoyi.user.mapper.AdConfigMapper;
import com.ruoyi.user.mapper.AdSlotMapper;
import com.ruoyi.user.service.IAdConfigService;

/**
 * 广告配置版本服务实现。
 *
 * 版本模型：
 *   · 只有一条 DRAFT；
 *   · 发布时把当前 DRAFT 置为 PUBLISHED，旧 PUBLISHED 置为 ARCHIVED；
 *   · 发布成功后复制一份新 DRAFT，版本号 +1；
 *   · 历史版本保留，可回滚为新版本。
 *
 * @author edu
 */
@Service
public class AdConfigServiceImpl implements IAdConfigService
{
    private static final String STATUS_DRAFT = "DRAFT";

    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private static final int DEFAULT_TTL = 300;

    private static final int DEFAULT_SCHEMA = 1;

    @Autowired
    private AdConfigMapper adConfigMapper;

    @Autowired
    private AdSlotMapper adSlotMapper;

    @Override
    public AdConfig getDraft()
    {
        AdConfig draft = adConfigMapper.selectDraft();
        if (draft != null)
        {
            hydrate(draft);
            return draft;
        }

        AdConfig published = adConfigMapper.selectPublished();
        AdConfig created = new AdConfig();
        created.setVersion((published == null || published.getVersion() == null ? 0 : published.getVersion()) + 1);
        created.setStatus(STATUS_DRAFT);
        created.setSchemaVersion(published == null ? DEFAULT_SCHEMA : published.getSchemaVersion());
        created.setTtlSeconds(published == null ? DEFAULT_TTL : published.getTtlSeconds());
        created.setGlobalJson(published == null ? defaultGlobalJson() : published.getGlobalJson());
        created.setRolloutJson(published == null ? defaultRolloutJson() : published.getRolloutJson());
        created.setCreateBy("system");
        created.setRemark("系统自动生成草稿");
        adConfigMapper.insertAdConfig(created);
        hydrate(created);
        return created;
    }

    @Override
    public AdConfig getPublished()
    {
        AdConfig published = adConfigMapper.selectPublished();
        if (published != null)
        {
            hydrate(published);
        }
        return published;
    }

    @Override
    public List<AdConfig> selectHistory()
    {
        List<AdConfig> list = adConfigMapper.selectHistory();
        for (AdConfig item : list)
        {
            hydrate(item);
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveDraft(AdConfig config, String user)
    {
        AdConfig draft = adConfigMapper.selectDraft();
        if (draft == null)
        {
            draft = getDraft();
        }
        validate(config);

        draft.setSchemaVersion(config.getSchemaVersion() == null ? DEFAULT_SCHEMA : config.getSchemaVersion());
        draft.setTtlSeconds(config.getTtlSeconds());
        draft.setGlobalJson(buildGlobalJson(config));
        draft.setRolloutJson(buildRolloutJson(config));
        draft.setUpdateBy(user);
        draft.setRemark(config.getRemark());
        if (adConfigMapper.updateDraft(draft) == 0)
        {
            throw new ServiceException("草稿已被处理，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(String user)
    {
        AdConfig draft = adConfigMapper.selectDraft();
        if (draft == null)
        {
            throw new ServiceException("没有可发布的草稿");
        }
        hydrate(draft);
        validate(draft);
        validateEnabledSlots();

        adConfigMapper.archivePublished();
        if (adConfigMapper.publish(draft.getConfigId(), user) == 0)
        {
            throw new ServiceException("发布失败，草稿状态已变化，请刷新后重试");
        }

        AdConfig next = new AdConfig();
        next.setVersion(draft.getVersion() + 1);
        next.setStatus(STATUS_DRAFT);
        next.setSchemaVersion(draft.getSchemaVersion());
        next.setTtlSeconds(draft.getTtlSeconds());
        next.setGlobalJson(draft.getGlobalJson());
        next.setRolloutJson(draft.getRolloutJson());
        next.setCreateBy(user);
        next.setRemark("发布 v" + draft.getVersion() + " 后自动生成");
        adConfigMapper.insertAdConfig(next);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollback(Long configId, String user)
    {
        AdConfig selected = adConfigMapper.selectAdConfigById(configId);
        if (selected == null)
        {
            throw new ServiceException("历史版本不存在");
        }
        if (STATUS_DRAFT.equals(selected.getStatus()))
        {
            throw new ServiceException("草稿不能回滚，请直接编辑或发布");
        }
        AdConfig draft = adConfigMapper.selectDraft();
        if (draft == null)
        {
            draft = getDraft();
        }
        draft.setSchemaVersion(selected.getSchemaVersion());
        draft.setTtlSeconds(selected.getTtlSeconds());
        draft.setGlobalJson(selected.getGlobalJson());
        draft.setRolloutJson(selected.getRolloutJson());
        draft.setUpdateBy(user);
        draft.setRemark("回滚自 v" + selected.getVersion());
        if (adConfigMapper.updateDraft(draft) == 0)
        {
            throw new ServiceException("回滚失败，草稿状态已变化");
        }
        publish(user);
    }

    @Override
    public Map<String, Object> buildPublicConfig(String scene)
    {
        AdConfig published = adConfigMapper.selectPublished();
        int version = published == null || published.getVersion() == null ? 0 : published.getVersion();
        int ttl = published == null || published.getTtlSeconds() == null ? DEFAULT_TTL : published.getTtlSeconds();
        JSONObject global = published == null ? parseObject(defaultGlobalJson()) : parseObject(published.getGlobalJson());
        JSONObject rollout = published == null ? parseObject(defaultRolloutJson()) : parseObject(published.getRolloutJson());

        List<Map<String, Object>> slots = new ArrayList<>();
        for (AdSlot slot : adSlotMapper.selectEnabledSlots(scene))
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("slotCode", slot.getSlotCode());
            item.put("slotName", slot.getSlotName());
            item.put("takuPlacementId", slot.getTakuPlacementId());
            item.put("type", slot.getSlotType());
            item.put("scene", slot.getScene());
            item.put("enabled", "1".equals(slot.getEnabled()));
            item.put("sort", slot.getSort() == null ? 0 : slot.getSort());
            item.put("policy", parseObject(slot.getPolicyJson()));
            slots.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("schemaVersion", published == null || published.getSchemaVersion() == null
                ? DEFAULT_SCHEMA : published.getSchemaVersion());
        data.put("version", version);
        data.put("ttlSeconds", ttl);
        data.put("global", global);
        if (rollout != null && !rollout.isEmpty())
        {
            data.put("rollout", rollout);
        }
        data.put("slots", slots);
        return data;
    }

    @Override
    public Map<String, Integer> getRewardPolicy()
    {
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("points", 10);
        result.put("dailyLimit", 3);
        result.put("minWatchSeconds", 15);

        AdSlot slot = adSlotMapper.selectAdSlotByCode("video_feed_reward");
        if (slot == null || !"1".equals(slot.getEnabled()))
        {
            return result;
        }
        JSONObject policy = parseObject(slot.getPolicyJson());
        if (policy == null)
        {
            return result;
        }
        result.put("points", clamp(policy.getIntValue("points"), 1, 1000, 10));
        result.put("dailyLimit", clamp(policy.getIntValue("dailyLimit"), 1, 100, 3));
        result.put("minWatchSeconds", clamp(policy.getIntValue("minWatchSeconds"), 15, 3600, 15));
        return result;
    }

    private void validate(AdConfig config)
    {
        if (config == null)
        {
            throw new ServiceException("配置不能为空");
        }
        if (config.getTtlSeconds() == null || config.getTtlSeconds() < 60 || config.getTtlSeconds() > 86400)
        {
            throw new ServiceException("缓存有效期必须在 60~86400 秒之间");
        }
        if (config.getMinIntervalSeconds() != null && config.getMinIntervalSeconds() < 0)
        {
            throw new ServiceException("最小间隔不能小于 0");
        }
        if (config.getMaxPerSession() != null && config.getMaxPerSession() < 0)
        {
            throw new ServiceException("单次会话上限不能小于 0");
        }
        if (config.getMaxPerDay() != null && config.getMaxPerDay() < 0)
        {
            throw new ServiceException("每日上限不能小于 0");
        }
        if (config.getPercent() != null && (config.getPercent() < 0 || config.getPercent() > 100))
        {
            throw new ServiceException("灰度百分比必须在 0~100 之间");
        }
    }

    private void validateEnabledSlots()
    {
        for (AdSlot slot : adSlotMapper.selectEnabledSlots(null))
        {
            if (StringUtils.isEmpty(slot.getTakuPlacementId()))
            {
                throw new ServiceException("广告位[" + slot.getSlotName() + "]未配置 placementId，不能发布");
            }
            if (parseObject(slot.getPolicyJson()) == null)
            {
                throw new ServiceException("广告位[" + slot.getSlotName() + "]策略 JSON 不合法，不能发布");
            }
        }
    }

    private void hydrate(AdConfig config)
    {
        JSONObject global = parseObject(config.getGlobalJson());
        if (global == null)
        {
            global = parseObject(defaultGlobalJson());
        }
        config.setGlobalEnabled(global.getBooleanValue("enabled"));
        config.setAutoPlayEnabled(global.getBooleanValue("autoPlayEnabled"));
        JSONObject frequency = global.getJSONObject("frequency");
        if (frequency == null)
        {
            frequency = new JSONObject();
        }
        config.setMinIntervalSeconds(frequency.getIntValue("minIntervalSeconds"));
        config.setMaxPerSession(frequency.getIntValue("maxPerSession"));
        config.setMaxPerDay(frequency.getIntValue("maxPerDay"));

        JSONObject rollout = parseObject(config.getRolloutJson());
        if (rollout == null)
        {
            rollout = parseObject(defaultRolloutJson());
        }
        config.setMinAppVersion(rollout.getString("minAppVersion"));
        config.setMaxAppVersion(rollout.getString("maxAppVersion"));
        config.setChannel(rollout.getString("channel"));
        config.setPercent(rollout.getIntValue("percent"));
    }

    private String buildGlobalJson(AdConfig config)
    {
        JSONObject global = new JSONObject();
        global.put("enabled", config.getGlobalEnabled() == null || config.getGlobalEnabled());
        global.put("autoPlayEnabled", config.getAutoPlayEnabled() == null || config.getAutoPlayEnabled());
        JSONObject frequency = new JSONObject();
        frequency.put("minIntervalSeconds", defaultValue(config.getMinIntervalSeconds(), 60));
        frequency.put("maxPerSession", defaultValue(config.getMaxPerSession(), 3));
        frequency.put("maxPerDay", defaultValue(config.getMaxPerDay(), 10));
        global.put("frequency", frequency);
        return global.toJSONString();
    }

    private String buildRolloutJson(AdConfig config)
    {
        JSONObject rollout = new JSONObject();
        rollout.put("minAppVersion", StringUtils.trim(config.getMinAppVersion()));
        rollout.put("maxAppVersion", StringUtils.trim(config.getMaxAppVersion()));
        rollout.put("channel", StringUtils.trim(config.getChannel()));
        rollout.put("percent", config.getPercent() == null ? 100 : config.getPercent());
        return rollout.toJSONString();
    }

    private JSONObject parseObject(String json)
    {
        if (StringUtils.isEmpty(json))
        {
            return new JSONObject();
        }
        try
        {
            JSONObject object = JSON.parseObject(json);
            return object == null ? new JSONObject() : object;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private int defaultValue(Integer value, int defaultValue)
    {
        return value == null ? defaultValue : value;
    }

    private int clamp(int value, int min, int max, int defaultValue)
    {
        if (value <= 0)
        {
            return defaultValue;
        }
        return Math.max(min, Math.min(max, value));
    }

    private String defaultGlobalJson()
    {
        return "{\"enabled\":true,\"autoPlayEnabled\":true,\"frequency\":{\"minIntervalSeconds\":60,\"maxPerSession\":3,\"maxPerDay\":10}}";
    }

    private String defaultRolloutJson()
    {
        return "{\"minAppVersion\":null,\"maxAppVersion\":null,\"channel\":null,\"percent\":100}";
    }
}
