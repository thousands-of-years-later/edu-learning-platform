package com.ruoyi.interaction.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.agent.CommunityIndexTrigger;
import com.ruoyi.interaction.domain.Comment;
import com.ruoyi.interaction.domain.Report;
import com.ruoyi.interaction.mapper.ReportMapper;
import com.ruoyi.interaction.service.ICommentService;
import com.ruoyi.interaction.service.INotificationService;
import com.ruoyi.interaction.service.IReportService;

/**
 * 举报 服务层实现
 *
 * 用户侧的三道闸，顺序不能反：
 *   1. 原因必须在字典里（客户端传的自由文本一律不认）
 *   2. 对象必须「可见」：帖子只接受已发布（status=0），评论只接受未隐藏未删除
 *   3. 频率 + 去重：同一人同一对象只能一次（唯一索引兜底并发），每天最多 20 条
 *
 * 处理侧的一致性靠两处 CAS：
 *   · handleReport 的 where status='0'：两个人同时点，只有一个人生效
 *   · offlinePost / hideCommentByAdmin 的 where 当前状态：内容已经被处理过就不重复处理、不重复通知
 *
 * 为什么下架帖子直接写 SQL 而不调 PostService：
 *   learning-community 依赖本模块，本模块反向依赖它会形成循环。
 *   PostMapper 的编辑接口还会顺带重算正文/状态机，这里只需要一个状态位，
 *   用一条带条件的 update 更精确（也只改这一列）。
 *
 * @author edu
 */
@Service
public class ReportServiceImpl implements IReportService
{
    @Autowired
    private ReportMapper reportMapper;

    @Autowired
    private ICommentService commentService;

    @Autowired
    private INotificationService notificationService;

    /** 举报成立后帖子立刻下架，索引必须同步摘掉，不能等节流窗口 */
    @Autowired
    private CommunityIndexTrigger communityIndexTrigger;

    @Override
    public List<Map<String, String>> selectReasons()
    {
        return reportMapper.selectReasons();
    }

    @Override
    @Transactional
    public Long reportPost(Long userId, Long postId, String reasonCode, String detail)
    {
        requireLogin(userId);
        if (postId == null)
        {
            throw new ServiceException("帖子ID不能为空");
        }
        String label = checkReason(reasonCode);
        String text = normalizeDetail(detail);

        Map<String, Object> post = reportMapper.selectPostForReport(postId);
        if (post == null || !Comment.DEL_FLAG_NORMAL.equals(asString(post.get("delFlag"))))
        {
            throw new ServiceException("内容不存在或已被删除");
        }
        // 只有已发布的帖子能被举报：草稿/待审核/已驳回本来就不对外，举报没有意义
        if (!"0".equals(asString(post.get("status"))))
        {
            throw new ServiceException("内容已下架，无法举报");
        }
        Long ownerId = asLong(post.get("userId"));
        if (ownerId != null && ownerId.equals(userId))
        {
            throw new ServiceException("不能举报自己发布的内容");
        }

        checkQuota(userId, Report.TARGET_POST, postId);
        return insertSafely(userId, Report.TARGET_POST, postId, reasonCode, label, text);
    }

    @Override
    @Transactional
    public Long reportComment(Long userId, Long commentId, String reasonCode, String detail)
    {
        requireLogin(userId);
        if (commentId == null)
        {
            throw new ServiceException("评论ID不能为空");
        }
        String label = checkReason(reasonCode);
        String text = normalizeDetail(detail);

        Map<String, Object> comment = reportMapper.selectCommentForReport(commentId);
        if (comment == null || !Comment.DEL_FLAG_NORMAL.equals(asString(comment.get("delFlag"))))
        {
            throw new ServiceException("评论不存在或已被删除");
        }
        // 已经隐藏的评论不用再举报一次，直接告诉用户「已处理」
        if (Comment.STATUS_HIDDEN.equals(asString(comment.get("status"))))
        {
            throw new ServiceException("该评论已被处理，无需举报");
        }
        Long ownerId = asLong(comment.get("userId"));
        if (ownerId != null && ownerId.equals(userId))
        {
            throw new ServiceException("不能举报自己发布的内容");
        }

        checkQuota(userId, Report.TARGET_COMMENT, commentId);
        return insertSafely(userId, Report.TARGET_COMMENT, commentId, reasonCode, label, text);
    }

    @Override
    public List<Report> selectReportList(Report query)
    {
        // 只做参数归一，不查库：控制器在 startPage() 之后调本方法，
        // 这里一旦查库，PageHelper 的分页参数会被那条查询吃掉（与 CommentServiceImpl 同一纪律）
        if (query == null)
        {
            query = new Report();
        }
        if (StringUtils.isNotEmpty(query.getTargetType())
                && !Report.isValidTargetType(query.getTargetType()))
        {
            throw new ServiceException("举报类型不合法");
        }
        if (StringUtils.isNotEmpty(query.getStatus())
                && !Report.STATUS_PENDING.equals(query.getStatus())
                && !Report.STATUS_ACCEPTED.equals(query.getStatus())
                && !Report.STATUS_REJECTED.equals(query.getStatus()))
        {
            throw new ServiceException("处理状态不合法");
        }
        query.setKeyword(StringUtils.trim(query.getKeyword()));
        return reportMapper.selectReportList(query);
    }

    @Override
    @Transactional
    public Map<String, Object> handle(Long reportId, String action, String remark, Long handleUserId)
    {
        if (reportId == null)
        {
            throw new ServiceException("举报ID不能为空");
        }
        if (handleUserId == null)
        {
            throw new ServiceException("请先登录");
        }
        boolean accept;
        if ("approve".equalsIgnoreCase(StringUtils.trim(action)))
        {
            accept = true;
        }
        else if ("reject".equalsIgnoreCase(StringUtils.trim(action)))
        {
            accept = false;
        }
        else
        {
            throw new ServiceException("处理动作不合法");
        }

        String text = StringUtils.trim(remark);
        if (text.length() > Report.MAX_DETAIL_LENGTH)
        {
            throw new ServiceException("处理备注不能超过" + Report.MAX_DETAIL_LENGTH + "个字");
        }

        Report old = reportMapper.selectReportById(reportId);
        if (old == null)
        {
            throw new ServiceException("举报记录不存在");
        }
        if (!Report.STATUS_PENDING.equals(old.getStatus()))
        {
            throw new ServiceException("该举报已处理，请勿重复操作");
        }

        String status = accept ? Report.STATUS_ACCEPTED : Report.STATUS_REJECTED;
        if (reportMapper.handleReport(reportId, status, handleUserId, text) == 0)
        {
            // 并发：另一个人先处理了
            throw new ServiceException("该举报已处理，请勿重复操作");
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("status", status);
        if (!accept)
        {
            result.put("targetState", "unchanged");
            result.put("notified", false);
            return result;
        }

        String targetState = "unknown";
        boolean notified = false;
        if (Report.TARGET_POST.equals(old.getTargetType()))
        {
            Map<String, Object> post = reportMapper.selectPostForReport(old.getTargetId());
            String title = post == null ? "" : asString(post.get("title"));
            Long ownerId = post == null ? null : asLong(post.get("userId"));
            if (reportMapper.offlinePost(old.getTargetId(), remarkFor(old, text)) > 0)
            {
                targetState = "offline";
                // 内容已下架：索引立即重建（在事务提交后执行，见 CommunityIndexTrigger）
                communityIndexTrigger.request(true);
                notified = notify(ownerId, handleUserId, Report.TARGET_POST, old.getTargetId(),
                        postNotice(title, old.getReasonText(), text));
            }
            else
            {
                // 内容已被删除或已下架：举报仍然算成立，只是不再重复通知
                targetState = "already_offline";
            }
        }
        else if (Report.TARGET_COMMENT.equals(old.getTargetType()))
        {
            Map<String, Object> hidden = commentService.hideCommentByAdmin(old.getTargetId());
            boolean changed = Boolean.TRUE.equals(hidden.get("hidden"));
            if (changed)
            {
                targetState = "hidden";
                Long ownerId = asLong(hidden.get("userId"));
                String navType = asString(hidden.get("targetType"));
                Long navId = asLong(hidden.get("targetId"));
                notified = notify(ownerId, handleUserId, navType, navId,
                        commentNotice(old.getReasonText(), text));
            }
            else
            {
                targetState = "already_hidden";
            }
        }

        // 同一条内容的其他待处理举报一并关闭：内容已经处理过了，
        // 留着它们只会让管理员重复点一遍、并且覆盖掉本次的处理备注
        reportMapper.closeOtherPending(old.getTargetType(), old.getTargetId(), handleUserId,
                "同内容其余举报随主记录一并处理");

        result.put("targetState", targetState);
        result.put("notified", notified);
        return result;
    }

    /**
     * 发审核通知
     *
     * fromUserId 填处理的管理员：learning_notification.from_user_id 是 NOT NULL，
     * 正好用它表达「谁处理的」，客户端也能显示成「官方」。
     * 通知正文【不带举报人信息】，避免把举报人暴露给被处罚方。
     */
    private boolean notify(Long toUserId, Long fromUserId, String targetType, Long targetId, String content)
    {
        if (toUserId == null || toUserId.equals(fromUserId))
        {
            return false;
        }
        notificationService.notifyAudit(toUserId, fromUserId, targetType, targetId, content);
        return true;
    }

    private String postNotice(String title, String reasonText, String remark)
    {
        String name = StringUtils.isEmpty(title) ? "你发布的帖子" : "你发布的帖子《" + shorten(title, 30) + "》";
        StringBuilder sb = new StringBuilder();
        sb.append(name).append("因“").append(reasonText).append("”被下架。");
        if (StringUtils.isNotEmpty(remark))
        {
            sb.append("处理说明：").append(remark);
        }
        return shorten(sb.toString(), 200);
    }

    private String commentNotice(String reasonText, String remark)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("你发表的评论因“").append(reasonText).append("”已被隐藏。");
        if (StringUtils.isNotEmpty(remark))
        {
            sb.append("处理说明：").append(remark);
        }
        return shorten(sb.toString(), 200);
    }

    /** 写进帖子 audit_remark 的处理说明，作者在「我的文章」能看到下架原因 */
    private String remarkFor(Report report, String remark)
    {
        String reason = StringUtils.isEmpty(report.getReasonText()) ? "违规" : report.getReasonText();
        String text = "举报处理：" + reason;
        if (StringUtils.isNotEmpty(remark))
        {
            text = text + "（" + remark + "）";
        }
        return shorten(text, 200);
    }

    private Long insertSafely(Long userId, String targetType, Long targetId,
                              String reasonCode, String reasonText, String detail)
    {
        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReasonCode(reasonCode);
        report.setReasonText(reasonText);
        report.setDetail(detail);
        try
        {
            reportMapper.insertReport(report);
        }
        catch (DuplicateKeyException e)
        {
            // 并发下两个请求同时过了 existsByReporter，唯一索引拦住后给同样的提示
            throw new ServiceException("你已举报过该内容，请等待处理结果");
        }
        return report.getReportId();
    }

    /**
     * 举报原因必须来自字典：客户端传什么就存什么，后台会出现一堆无法统计的自由文本
     */
    private String checkReason(String reasonCode)
    {
        String code = StringUtils.trim(reasonCode);
        if (StringUtils.isEmpty(code))
        {
            throw new ServiceException("请选择举报原因");
        }
        String label = reportMapper.selectReasonLabel(code);
        if (StringUtils.isEmpty(label))
        {
            throw new ServiceException("举报原因不合法");
        }
        return label;
    }

    private String normalizeDetail(String detail)
    {
        String text = StringUtils.trim(detail);
        if (text.length() > Report.MAX_DETAIL_LENGTH)
        {
            throw new ServiceException("补充说明不能超过" + Report.MAX_DETAIL_LENGTH + "个字");
        }
        return text;
    }

    /** 去重 + 频率限制（去重的最终防线是 uk_reporter_target） */
    private void checkQuota(Long userId, String targetType, Long targetId)
    {
        if (reportMapper.existsByReporter(userId, targetType, targetId) > 0)
        {
            throw new ServiceException("你已举报过该内容，请等待处理结果");
        }
        if (reportMapper.countTodayByReporter(userId) >= Report.DAILY_LIMIT)
        {
            throw new ServiceException("今天的举报次数已用完（每天最多" + Report.DAILY_LIMIT + "次），请明天再试");
        }
    }

    private void requireLogin(Long userId)
    {
        if (userId == null)
        {
            throw new ServiceException("请先登录");
        }
    }

    private String shorten(String text, int max)
    {
        if (text == null)
        {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max);
    }

    private String asString(Object value)
    {
        return value == null ? "" : String.valueOf(value);
    }

    private Long asLong(Object value)
    {
        if (value == null)
        {
            return null;
        }
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty())
        {
            return null;
        }
        try
        {
            return Long.valueOf(text);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}
