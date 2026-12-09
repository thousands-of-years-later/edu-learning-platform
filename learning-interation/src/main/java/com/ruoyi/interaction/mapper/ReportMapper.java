package com.ruoyi.interaction.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.interaction.domain.Report;

/**
 * 举报 数据层
 *
 * 与 CommentMapper 同一思路：被举报对象的归属人、标题、状态直接用 SQL 查
 * learning_post / learning_comment，不反向依赖 learning-community 模块，
 * 避免出现 learning-community → learning-interation → learning-community 的循环依赖。
 *
 * @author edu
 */
public interface ReportMapper
{
    /**
     * 插入一条举报（uk_reporter_target 拦住重复举报）
     *
     * @param report 举报（reportId 由 useGeneratedKeys 回填）
     * @return 影响行数
     */
    public int insertReport(Report report);

    /**
     * 按ID查举报（不过滤状态，处理前要先拿到 targetType / targetId / status）
     */
    public Report selectReportById(@Param("reportId") Long reportId);

    /**
     * 后台举报列表（分页由上层 PageHelper 驱动）
     *
     * @param query 查询条件（status / targetType / keyword）
     * @return 举报集合（含内容作者、内容状态、同内容举报数）
     */
    public List<Report> selectReportList(Report query);

    /**
     * CAS 处理举报：只有 status='0' 的记录会被更新
     *
     * @return 影响行数（1 = 本次处理成功；0 = 已被别人处理或记录不存在）
     */
    public int handleReport(@Param("reportId") Long reportId,
                            @Param("status") String status,
                            @Param("handleUserId") Long handleUserId,
                            @Param("remark") String remark);

    /**
     * 举报成立时，把同一内容其余【待处理】记录一并关闭
     *
     * 不关闭的话，一条被 5 个人举报的评论会让管理员处理 5 次，
     * 而第 2 次开始内容已经是隐藏状态，操作没有意义。
     */
    public int closeOtherPending(@Param("targetType") String targetType,
                                 @Param("targetId") Long targetId,
                                 @Param("handleUserId") Long handleUserId,
                                 @Param("remark") String remark);

    /**
     * 同一举报人当天已举报次数（频率限制）
     */
    public int countTodayByReporter(@Param("reporterId") Long reporterId);

    /**
     * 该用户是否已举报过这个对象（给出友好提示，唯一索引是最后一道防线）
     */
    public int existsByReporter(@Param("reporterId") Long reporterId,
                                @Param("targetType") String targetType,
                                @Param("targetId") Long targetId);

    /**
     * 举报原因文案（字典 report_reason）
     *
     * @return 不存在返回 null
     */
    public String selectReasonLabel(@Param("code") String code);

    /**
     * 举报原因列表（给客户端渲染选择面板，只返回启用的）
     *
     * @return [{code, label}, ...]
     */
    public List<Map<String, String>> selectReasons();

    /**
     * 取被举报帖子的归属人、标题、状态
     *
     * @return Map（postId / userId / title / status / delFlag）；不存在返回 null
     */
    public Map<String, Object> selectPostForReport(@Param("postId") Long postId);

    /**
     * 取被举报评论的归属人、所属内容、状态
     *
     * @return Map（commentId / userId / targetType / targetId / status / delFlag）；不存在返回 null
     */
    public Map<String, Object> selectCommentForReport(@Param("commentId") Long commentId);

    /**
     * 下架帖子（举报成立）
     *
     * 只动 status='0' 的已发布帖子，已下架/已删除的返回 0 行，调用方据此跳过通知。
     */
    public int offlinePost(@Param("postId") Long postId, @Param("remark") String remark);
}
