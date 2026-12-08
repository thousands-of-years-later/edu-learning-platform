package com.ruoyi.user.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.user.domain.AdSlot;

/**
 * 广告位数据层。
 *
 * @author edu
 */
public interface AdSlotMapper
{
    List<AdSlot> selectAdSlotList(AdSlot slot);

    AdSlot selectAdSlotById(Long slotId);

    AdSlot selectAdSlotByCode(@Param("slotCode") String slotCode);

    List<AdSlot> selectEnabledSlots(@Param("scene") String scene);

    int insertAdSlot(AdSlot slot);

    int updateAdSlot(AdSlot slot);

    int deleteAdSlotByIds(@Param("slotIds") Long[] slotIds, @Param("updateBy") String updateBy);
}
