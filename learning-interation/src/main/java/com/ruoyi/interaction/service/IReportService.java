package com.ruoyi.interaction.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.interaction.domain.Report;

/**
 * 举报 服务层
 *
 * 用户侧：举报帖子 / 评论（一次性写入，不做异步队列 —— 举报量级远小于评论，同步写库足够）。
 * 后台侧：列表查询 + 处理（下架帖子 / 隐藏评论 + 通知作者）。
 *
 * @author edu
 */
public interface IReportService
{
    /**
     * 举报原因列表（字典 report_reason，启用项按排序号返回）
     *
     * @return [{code, label}, ...]
     */
    public List<Map<String, String>> selectReasons();

    /**
     * 举报帖子
     *
     * @param userId     举报人（取自 ApiContext，不接受前端传入）
     * @param postId     帖子ID
     * @param reasonCode 原因编码（必须在字典内）
     * @param detail     补充说明（可空，≤200 字）
     * @return 举报ID
     */
    public Long reportPost(Long userId, Long postId, String reasonCode, String detail);

    /**
     * 举报评论
     *
     * @param userId     举报人
     * @param commentId  评论ID
     * @param reasonCode 原因编码
     * @param detail     补充说明（可空）
     * @return 举报ID
     */
    public Long reportComment(Long userId, Long commentId, String reasonCode, String detail);

    /**
     * 后台举报列表（分页由上层 PageHelper 驱动）
     */
    public List<Report> selectReportList(Report query);

    /**
     * 处理举报
     *
     * @param reportId     举报ID
     * @param action       approve = 举报成立（下架/隐藏）；reject = 驳回
     * @param remark       处理备注（可空，≤200 字）
     * @param handleUserId 处理人（后台登录用户）
     * @return {status, targetState, notified}
     */
    public Map<String, Object> handle(Long reportId, String action, String remark, Long handleUserId);
}
