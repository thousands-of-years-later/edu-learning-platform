package com.ruoyi.community.domain;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 统一审核列表项：课程与帖子合并展示。
 *
 * 只读 DTO，不映射单张表；auditStatus 统一成
 * PENDING / APPROVED / REJECTED，前端不用区分课程与帖子的原始状态值。
 *
 * @author edu
 */
public class AuditItem
{
    /** 内容类型：course / post / category */
    private String itemType;

    /** 课程ID、帖子ID或类别删除申请ID */
    private Long itemId;

    /** 课程名称或帖子标题 */
    private String title;

    /** 类别名称 */
    private String categoryName;

    /** 作者名称 */
    private String authorName;

    /** 统一审核状态 PENDING / APPROVED / REJECTED */
    private String auditStatus;

    /** 审核人；帖子没有独立审核人字段，取最后操作人 */
    private String auditBy;

    /** 审核时间；帖子取最后操作时间 */
    private Date auditTime;

    /** 提交时间 */
    private Date submitTime;

    /** 审核备注 / 驳回原因 */
    private String auditRemark;

    /** 删除申请原因；课程与帖子为空 */
    private String applyReason;

    /** 标题关键字过滤，不参与返回列 */
    private String keyword;

    /** 课程售价；帖子为空 */
    private BigDecimal price;

    /** 帖子是否精华；课程为空 */
    private String isFeatured;

    public String getItemType()
    {
        return itemType;
    }

    public void setItemType(String itemType)
    {
        this.itemType = itemType;
    }

    public Long getItemId()
    {
        return itemId;
    }

    public void setItemId(Long itemId)
    {
        this.itemId = itemId;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getCategoryName()
    {
        return categoryName;
    }

    public void setCategoryName(String categoryName)
    {
        this.categoryName = categoryName;
    }

    public String getAuthorName()
    {
        return authorName;
    }

    public void setAuthorName(String authorName)
    {
        this.authorName = authorName;
    }

    public String getAuditStatus()
    {
        return auditStatus;
    }

    public void setAuditStatus(String auditStatus)
    {
        this.auditStatus = auditStatus;
    }

    public String getAuditBy()
    {
        return auditBy;
    }

    public void setAuditBy(String auditBy)
    {
        this.auditBy = auditBy;
    }

    public Date getAuditTime()
    {
        return auditTime;
    }

    public void setAuditTime(Date auditTime)
    {
        this.auditTime = auditTime;
    }

    public Date getSubmitTime()
    {
        return submitTime;
    }

    public void setSubmitTime(Date submitTime)
    {
        this.submitTime = submitTime;
    }

    public String getAuditRemark()
    {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark)
    {
        this.auditRemark = auditRemark;
    }

    public String getApplyReason()
    {
        return applyReason;
    }

    public void setApplyReason(String applyReason)
    {
        this.applyReason = applyReason;
    }

    public BigDecimal getPrice()
    {
        return price;
    }

    public void setPrice(BigDecimal price)
    {
        this.price = price;
    }

    public String getIsFeatured()
    {
        return isFeatured;
    }

    public void setIsFeatured(String isFeatured)
    {
        this.isFeatured = isFeatured;
    }

    public String getKeyword()
    {
        return keyword;
    }

    public void setKeyword(String keyword)
    {
        this.keyword = keyword;
    }
}
