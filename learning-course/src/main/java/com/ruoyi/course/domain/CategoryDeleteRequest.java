package com.ruoyi.course.domain;

import java.util.Date;

/**
 * 课程类别删除申请。
 *
 * 普通用户不能直接删除类别，只能提交申请；管理员在审核中心通过后
 * 才真正执行逻辑删除。category_name / category_path 是提交时的快照，
 * 避免类别后续改名或删除后审核列表无法显示。
 *
 * @author edu
 */
public class CategoryDeleteRequest
{
    /** 申请ID */
    private Long requestId;

    /** 类别ID */
    private Long categoryId;

    /** 类别名称（提交时快照） */
    private String categoryName;

    /** 类别完整路径（提交时快照） */
    private String categoryPath;

    /** 类别类型 */
    private String categoryType;

    /** 申请人ID */
    private Long requesterId;

    /** 申请人账号 */
    private String requesterName;

    /** 申请删除原因 */
    private String applyReason;

    /** 审核状态：PENDING / APPROVED / REJECTED */
    private String auditStatus;

    /** 审核人 */
    private String auditBy;

    /** 审核时间 */
    private Date auditTime;

    /** 审核备注 / 驳回原因 */
    private String auditRemark;

    /** 申请时间 */
    private Date createTime;

    public Long getRequestId()
    {
        return requestId;
    }

    public void setRequestId(Long requestId)
    {
        this.requestId = requestId;
    }

    public Long getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Long categoryId)
    {
        this.categoryId = categoryId;
    }

    public String getCategoryName()
    {
        return categoryName;
    }

    public void setCategoryName(String categoryName)
    {
        this.categoryName = categoryName;
    }

    public String getCategoryPath()
    {
        return categoryPath;
    }

    public void setCategoryPath(String categoryPath)
    {
        this.categoryPath = categoryPath;
    }

    public String getCategoryType()
    {
        return categoryType;
    }

    public void setCategoryType(String categoryType)
    {
        this.categoryType = categoryType;
    }

    public Long getRequesterId()
    {
        return requesterId;
    }

    public void setRequesterId(Long requesterId)
    {
        this.requesterId = requesterId;
    }

    public String getRequesterName()
    {
        return requesterName;
    }

    public void setRequesterName(String requesterName)
    {
        this.requesterName = requesterName;
    }

    public String getApplyReason()
    {
        return applyReason;
    }

    public void setApplyReason(String applyReason)
    {
        this.applyReason = applyReason;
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

    public String getAuditRemark()
    {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark)
    {
        this.auditRemark = auditRemark;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }
}
