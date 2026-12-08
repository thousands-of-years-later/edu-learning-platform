package com.ruoyi.user.service.impl;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson.JSON;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.user.domain.AdSlot;
import com.ruoyi.user.mapper.AdSlotMapper;
import com.ruoyi.user.service.IAdSlotService;

/**
 * 广告位服务实现。
 *
 * @author edu
 */
@Service
public class AdSlotServiceImpl implements IAdSlotService
{
    private static final List<String> TYPES = Arrays.asList("splash", "reward", "native");

    private static final List<String> SCENES = Arrays.asList("startup", "video", "home", "community", "task", "global");

    @Autowired
    private AdSlotMapper adSlotMapper;

    @Override
    public List<AdSlot> selectAdSlotList(AdSlot slot)
    {
        return adSlotMapper.selectAdSlotList(slot);
    }

    @Override
    public AdSlot selectAdSlotById(Long slotId)
    {
        return adSlotMapper.selectAdSlotById(slotId);
    }

    @Override
    public boolean checkSlotCodeUnique(AdSlot slot)
    {
        String slotCode = StringUtils.trim(slot.getSlotCode());
        AdSlot info = adSlotMapper.selectAdSlotByCode(slotCode);
        if (info == null)
        {
            return true;
        }
        Long slotId = slot.getSlotId() == null ? -1L : slot.getSlotId();
        return info.getSlotId().longValue() == slotId.longValue();
    }

    @Override
    public int insertAdSlot(AdSlot slot)
    {
        normalizeAndValidate(slot);
        if (!checkSlotCodeUnique(slot))
        {
            throw new ServiceException("广告位编码已存在");
        }
        return adSlotMapper.insertAdSlot(slot);
    }

    @Override
    public int updateAdSlot(AdSlot slot)
    {
        if (slot.getSlotId() == null || adSlotMapper.selectAdSlotById(slot.getSlotId()) == null)
        {
            throw new ServiceException("广告位不存在或已被删除");
        }
        normalizeAndValidate(slot);
        if (!checkSlotCodeUnique(slot))
        {
            throw new ServiceException("广告位编码已存在");
        }
        return adSlotMapper.updateAdSlot(slot);
    }

    @Override
    public int deleteAdSlotByIds(String ids, String updateBy)
    {
        Long[] slotIds = Convert.toLongArray(ids);
        if (slotIds == null || slotIds.length == 0)
        {
            throw new ServiceException("未选择要删除的广告位");
        }
        return adSlotMapper.deleteAdSlotByIds(slotIds, updateBy);
    }

    @Override
    public List<AdSlot> selectEnabledSlots(String scene)
    {
        return adSlotMapper.selectEnabledSlots(scene);
    }

    private void normalizeAndValidate(AdSlot slot)
    {
        slot.setSlotCode(StringUtils.trim(slot.getSlotCode()));
        slot.setSlotName(StringUtils.trim(slot.getSlotName()));
        slot.setTakuPlacementId(StringUtils.trim(slot.getTakuPlacementId()));
        slot.setSlotType(StringUtils.trim(slot.getSlotType()));
        slot.setScene(StringUtils.trim(slot.getScene()));

        if (StringUtils.isEmpty(slot.getSlotCode()) || !slot.getSlotCode().matches("^[a-z0-9_]{2,64}$"))
        {
            throw new ServiceException("广告位编码只能是小写字母、数字、下划线，长度 2~64");
        }
        if (StringUtils.isEmpty(slot.getSlotName()))
        {
            throw new ServiceException("广告位名称不能为空");
        }
        if (StringUtils.isEmpty(slot.getTakuPlacementId()))
        {
            throw new ServiceException("Taku placementId 不能为空");
        }
        if (!TYPES.contains(slot.getSlotType()))
        {
            throw new ServiceException("广告形态仅支持 splash / reward / native");
        }
        if (!SCENES.contains(slot.getScene()))
        {
            throw new ServiceException("广告场景不合法");
        }
        if (StringUtils.isEmpty(slot.getEnabled()))
        {
            slot.setEnabled("1");
        }
        if (!"0".equals(slot.getEnabled()) && !"1".equals(slot.getEnabled()))
        {
            throw new ServiceException("启用状态只能是 0 或 1");
        }
        if (slot.getSort() == null)
        {
            slot.setSort(0);
        }
        if (slot.getSort() < 0)
        {
            throw new ServiceException("排序不能小于 0");
        }
        String policy = StringUtils.trim(slot.getPolicyJson());
        if (StringUtils.isEmpty(policy))
        {
            policy = "{}";
        }
        try
        {
            JSON.parseObject(policy);
        }
        catch (Exception e)
        {
            throw new ServiceException("策略 JSON 格式不正确");
        }
        slot.setPolicyJson(policy);
    }
}
