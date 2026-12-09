package com.ruoyi.interaction.domain;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 举报表 learning_report
 *
 * 一张表管【帖子】和【评论】两种被举报对象：
 *   target_type = 1 帖子（learning_post.post_id）
 *   target_type = 2 评论（learning_comment.comment_id）
 *
 * 与 Comment 的 target_type（1帖子 2课程 3短视频）【不是同一套编码】，别混用：
 * 那边的 2 是课程，这里的 2 是评论。两套编码各自在自己的模块内闭合，不互相透传。
 *
 * 状态流转只有单向三条：
 *   0 待处理 → 1 举报成立（内容下架/隐藏）→ 结束
 *   0 待处理 → 2 已驳回（内容不动）→ 结束
 * 处理过的记录不再变更，重复点击靠 where status='0' 的 CAS 挡住。
 *
 * reason_text 是举报时的原因文案快照：字典以后改词，历史记录仍显示当时的说法。
 *
 * 同一用户对同一对象只能举报一次（uk_reporter_target），
 * 但不同用户可以举报同一条内容 —— 后台按内容展示「同内容举报数」，
 * 处理一条时把该内容其余待处理记录一并关闭（见 ReportServiceImpl.handle）。
 *
 * 故意不继承 BaseEntity：本表没有 create_by / update_by / remark。
 *
 * @author edu
 */
public class Report implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 被举报对象：帖子 */
    public static final String TARGET_POST = "1";

    /** 被举报对象：评论 */
    public static final String TARGET_COMMENT = "2";

    /** 处理状态：待处理 */
    public static final String STATUS_PENDING = "0";

    /** 处理状态：举报成立（已下架/隐藏） */
    public static final String STATUS_ACCEPTED = "1";

    /** 处理状态：已驳回 */
    public static final String STATUS_REJECTED = "2";

    /** 补充说明最大长度，必须与 learning_report.detail 的 varchar(200) 保持一致 */
    public static final int MAX_DETAIL_LENGTH = 200;

    /** 同一举报人每天最多举报次数 */
    public static final int DAILY_LIMIT = 20;

    /** 举报原因字典类型 */
    public static final String REASON_DICT_TYPE = "report_reason";

    private Long reportId;

    /** 被举报对象类型（1帖子 2评论） */
    private String targetType;

    /** 被举报对象ID */
    private Long targetId;

    /** 举报人用户ID */
    private Long reporterId;

    /** 举报原因编码（字典 report_reason） */
    private String reasonCode;

    /** 举报原因文案快照 */
    private String reasonText;

    /** 补充说明（≤200 字） */
    private String detail;

    /** 处理状态（0待处理 1举报成立 2已驳回） */
    private String status;

    /** 处理人用户ID */
    private Long handleUserId;

    /** 处理时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date handleTime;

    /** 处理备注 */
    private String handleRemark;

    /** 举报时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    // ---------- 以下为非本表列，后台列表展示用 ----------

    /** 举报人登录名 */
    private String reporterName;

    /** 处理人登录名 */
    private String handleUserName;

    /** 原因文案（按当前字典取，历史记录优先用 reasonText） */
    private String reasonLabel;

    /** 被举报内容标题（帖子标题；评论取正文摘要） */
    private String targetTitle;

    /** 被举报内容摘要 */
    private String targetPreview;

    /** 内容作者用户ID */
    private Long targetOwnerId;

    /** 内容作者登录名 */
    private String targetOwnerName;

    /** 内容当前状态：normal / offline / hidden / deleted */
    private String targetState;

    /** 同一内容被举报总次数 */
    private Integer sameTargetCount;

    /** 查询条件：关键词（匹配帖子标题 / 评论正文 / 补充说明） */
    private String keyword;

    public Long getReportId()
    {
        return reportId;
    }

    public void setReportId(Long reportId)
    {
        this.reportId = reportId;
    }

    public String getTargetType()
    {
        return targetType;
    }

    public void setTargetType(String targetType)
    {
        this.targetType = targetType;
    }

    public Long getTargetId()
    {
        return targetId;
    }

    public void setTargetId(Long targetId)
    {
        this.targetId = targetId;
    }

    public Long getReporterId()
    {
        return reporterId;
    }

    public void setReporterId(Long reporterId)
    {
        this.reporterId = reporterId;
    }

    public String getReasonCode()
    {
        return reasonCode;
    }

    public void setReasonCode(String reasonCode)
    {
        this.reasonCode = reasonCode;
    }

    public String getReasonText()
    {
        return reasonText;
    }

    public void setReasonText(String reasonText)
    {
        this.reasonText = reasonText;
    }

    public String getDetail()
    {
        return detail;
    }

    public void setDetail(String detail)
    {
        this.detail = detail;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Long getHandleUserId()
    {
        return handleUserId;
    }

    public void setHandleUserId(Long handleUserId)
    {
        this.handleUserId = handleUserId;
    }

    public Date getHandleTime()
    {
        return handleTime;
    }

    public void setHandleTime(Date handleTime)
    {
        this.handleTime = handleTime;
    }

    public String getHandleRemark()
    {
        return handleRemark;
    }

    public void setHandleRemark(String handleRemark)
    {
        this.handleRemark = handleRemark;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public String getReporterName()
    {
        return reporterName;
    }

    public void setReporterName(String reporterName)
    {
        this.reporterName = reporterName;
    }

    public String getHandleUserName()
    {
        return handleUserName;
    }

    public void setHandleUserName(String handleUserName)
    {
        this.handleUserName = handleUserName;
    }

    public String getReasonLabel()
    {
        return reasonLabel;
    }

    public void setReasonLabel(String reasonLabel)
    {
        this.reasonLabel = reasonLabel;
    }

    public String getTargetTitle()
    {
        return targetTitle;
    }

    public void setTargetTitle(String targetTitle)
    {
        this.targetTitle = targetTitle;
    }

    public String getTargetPreview()
    {
        return targetPreview;
    }

    public void setTargetPreview(String targetPreview)
    {
        this.targetPreview = targetPreview;
    }

    public Long getTargetOwnerId()
    {
        return targetOwnerId;
    }

    public void setTargetOwnerId(Long targetOwnerId)
    {
        this.targetOwnerId = targetOwnerId;
    }

    public String getTargetOwnerName()
    {
        return targetOwnerName;
    }

    public void setTargetOwnerName(String targetOwnerName)
    {
        this.targetOwnerName = targetOwnerName;
    }

    public String getTargetState()
    {
        return targetState;
    }

    public void setTargetState(String targetState)
    {
        this.targetState = targetState;
    }

    public Integer getSameTargetCount()
    {
        return sameTargetCount;
    }

    public void setSameTargetCount(Integer sameTargetCount)
    {
        this.sameTargetCount = sameTargetCount;
    }

    public String getKeyword()
    {
        return keyword;
    }

    public void setKeyword(String keyword)
    {
        this.keyword = keyword;
    }

    /** 被举报对象类型是否合法 */
    public static boolean isValidTargetType(String t)
    {
        return TARGET_POST.equals(t) || TARGET_COMMENT.equals(t);
    }
}
