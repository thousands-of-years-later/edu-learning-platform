package com.ruoyi.user.service;

import java.util.List;
import com.ruoyi.user.domain.AdSlot;

/**
 * 广告位服务。
 *
 * @author edu
 */
public interface IAdSlotService
{
    List<AdSlot> selectAdSlotList(AdSlot slot);

    AdSlot selectAdSlotById(Long slotId);

    boolean checkSlotCodeUnique(AdSlot slot);

    int insertAdSlot(AdSlot slot);

    int updateAdSlot(AdSlot slot);

    int deleteAdSlotByIds(String ids, String updateBy);

    List<AdSlot> selectEnabledSlots(String scene);
}
