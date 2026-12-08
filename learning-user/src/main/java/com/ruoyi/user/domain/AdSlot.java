package com.ruoyi.user.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 广告位 learning_ad_slot。
 *
 * policy_json 按广告形态存不同策略，例如 reward 的积分、每日上限、观看秒数，
 * splash 的等待/最短展示时长，native 的位置/高度。
 *
 * @author edu
 */
public class AdSlot extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 广告位ID */
    private Long slotId;

    /** 广告位编码，客户端按它取配置 */
    @NotBlank(message = "广告位编码不能为空")
    @Size(max = 64, message = "广告位编码不能超过64个字符")
    private String slotCode;

    /** 运营名称 */
    @NotBlank(message = "广告位名称不能为空")
    @Size(max = 100, message = "广告位名称不能超过100个字符")
    private String slotName;

    /** Taku 广告位ID */
    @NotBlank(message = "Taku placementId 不能为空")
    @Size(max = 100, message = "Taku placementId 不能超过100个字符")
    private String takuPlacementId;

    /** 形态：splash / reward / native */
    @NotBlank(message = "广告形态不能为空")
    private String slotType;

    /** 场景：startup / video / home / community / task / global */
    @NotBlank(message = "广告场景不能为空")
    private String scene;

    /** 是否启用：1启用 0停用 */
    private String enabled;

    /** 同场景排序，数值小的优先 */
    private Integer sort;

    /** 策略 JSON */
    private String policyJson;

    /** 删除标志：0存在 2删除 */
    private String delFlag;

    public Long getSlotId()
    {
        return slotId;
    }

    public void setSlotId(Long slotId)
    {
        this.slotId = slotId;
    }

    public String getSlotCode()
    {
        return slotCode;
    }

    public void setSlotCode(String slotCode)
    {
        this.slotCode = slotCode;
    }

    public String getSlotName()
    {
        return slotName;
    }

    public void setSlotName(String slotName)
    {
        this.slotName = slotName;
    }

    public String getTakuPlacementId()
    {
        return takuPlacementId;
    }

    public void setTakuPlacementId(String takuPlacementId)
    {
        this.takuPlacementId = takuPlacementId;
    }

    public String getSlotType()
    {
        return slotType;
    }

    public void setSlotType(String slotType)
    {
        this.slotType = slotType;
    }

    public String getScene()
    {
        return scene;
    }

    public void setScene(String scene)
    {
        this.scene = scene;
    }

    public String getEnabled()
    {
        return enabled;
    }

    public void setEnabled(String enabled)
    {
        this.enabled = enabled;
    }

    public Integer getSort()
    {
        return sort;
    }

    public void setSort(Integer sort)
    {
        this.sort = sort;
    }

    public String getPolicyJson()
    {
        return policyJson;
    }

    public void setPolicyJson(String policyJson)
    {
        this.policyJson = policyJson;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }
}
