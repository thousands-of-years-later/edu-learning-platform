package com.ruoyi.course.service;

/**
 * 课程类别删除申请服务。
 *
 * @author edu
 */
public interface ICategoryDeleteRequestService
{
    /**
     * 提交删除申请。
     *
     * 只允许申请人删除自己创建的三级叶子类别，且类别下不能有子类别或关联内容。
     *
     * @param categoryId 类别ID
     * @param categoryType 类别类型
     * @param reason 申请原因
     * @param requesterId 申请人ID
     * @param requesterName 申请人账号
     */
    void submitRequest(Long categoryId, String categoryType, String reason, Long requesterId, String requesterName);

    /**
     * 管理员审核通过并删除类别。
     *
     * @param requestId 申请ID
     * @param auditBy 审核人
     * @param remark 审核备注
     */
    void approve(Long requestId, String auditBy, String remark);

    /**
     * 管理员驳回申请。
     *
     * @param requestId 申请ID
     * @param auditBy 审核人
     * @param remark 驳回原因
     */
    void reject(Long requestId, String auditBy, String remark);
}
