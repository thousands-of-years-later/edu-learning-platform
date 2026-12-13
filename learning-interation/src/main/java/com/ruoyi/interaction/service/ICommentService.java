package com.ruoyi.interaction.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.interaction.domain.Comment;

/**
 * 评论 服务层
 *
 * @author edu
 */
public interface ICommentService
{
    /**
     * 发表评论 / 回复评论
     *
     * @param userId     评论人用户ID（由控制器从登录态取，绝不接受前端传入）
     * @param targetType 目标类型（1帖子 2课程 3短视频）
     * @param targetId   目标ID（课程评论传 course_id，不是课程内视频的 video_id）
     * @param content    评论内容（纯文本）
     * @param parentId   被回复的评论ID（null = 一级评论，旧客户端行为完全不变；
     *                   非 null = 二级评论：挂在 parentId 所属【一级评论】下，
     *                   被回复人由服务端从被回复评论的作者推导，前端不用也不能传）
     * @return {commentId: 新评论ID, count: 该目标的最新评论总数（含二级评论）}
     */
    public Map<String, Object> insertComment(Long userId, String targetType, Long targetId, String content, Long parentId);

    /**
     * 校验目标是否可评论（参数合法 + 存在且可见），不合法直接抛 ServiceException
     *
     * 【必须在控制器的 startPage() 之前调用】：PageHelper 的分页参数挂在 ThreadLocal 上，
     * 会被它之后的【第一条】查询消费掉 —— 本方法里就有查询（existsXxx），
     * 先开分页会让分页作用在存在性校验上，真正要分页的列表查询反而没有 LIMIT。
     *
     * @param targetType 目标类型（1帖子 2课程 3短视频）
     * @param targetId   目标ID
     */
    public void checkTarget(String targetType, Long targetId);

    /**
     * 查询某个目标下的评论列表（一级评论 + 其 children 二级回复；分页由控制器 startPage() 驱动）
     *
     * 调用方必须先调 checkTarget()：本方法只做参数校验与树组装，
     * 【不做存在性校验】（那会是一条额外查询，见 checkTarget 的说明）。
     *
     * 分页的是【一级评论】（TableDataInfo.total = 一级评论数），每条一级评论的 children
     * 是它的全部二级回复（一次 in 查询取回，不是 N+1；无回复时是空数组）。
     *
     * @param targetType 目标类型（1帖子 2课程 3短视频）
     * @param targetId   目标ID
     * @return 一级评论集合（children 已填充）
     */
    public List<Comment> selectCommentList(String targetType, Long targetId);

    /**
     * 删除自己发表的评论（逻辑删除）
     *
     * 目标类型/ID 取自评论本身，不接受前端传入，避免删自己的评论却减了别人的计数。
     *
     * 删【一级评论】会级联软删它名下的全部二级评论（那些回复的作者可能是别人），
     * 计数按实际删除行数减少；删【二级评论】只删自己那一条。
     *
     * @param userId    操作用户ID（由控制器从登录态取）
     * @param commentId 评论ID（一级或二级都行）
     * @return {count: 该目标的最新评论总数（含二级评论）}
     */
    public Map<String, Object> deleteComment(Long userId, Long commentId);

    /**
     * 修改自己发表的评论
     *
     * 只改正文，不动目标、楼层、被回复人：改内容不该把评论挪到别的内容下，
     * 也不该改写「回复了谁」的语义。已删除、已被违规隐藏的评论不允许再改。
     *
     * @param userId    操作用户ID（由控制器从登录态取）
     * @param commentId 评论ID
     * @param content   新正文（纯文本，≤500 字）
     * @return {commentId, content}
     */
    public Map<String, Object> updateComment(Long userId, Long commentId, String content);

    /**
     * 后台修改评论（管理员可改任何人的评论）
     *
     * 与 updateComment 的差别只有"不校验作者"；同样只写正文，不动归属与楼层。
     * 已删除的评论不能再改（保留原状供追溯）。
     *
     * @param commentId 评论ID
     * @param content   新正文
     * @return {commentId, content}
     */
    public Map<String, Object> updateCommentByAdmin(Long commentId, String content);

    /**
     * 内容简介（标题 + 阅读/点赞/收藏/评论数），给"从内容页查看评论"的页面头部用
     *
     * @param targetType 目标类型（1帖子 2课程 3短视频）
     * @param targetId   目标ID
     * @return 内容不存在/参数不合法时返回 null
     */
    public Map<String, Object> selectTargetBrief(String targetType, Long targetId);

    /**
     * 某目标的真实评论总数（含回复），页面头部展示用
     */
    public int countByTarget(String targetType, Long targetId);

    /**
     * 后台删除评论（管理员可删任何人的评论）
     *
     * 与 deleteComment 的差别只有"不校验作者"，其余语义一致：
     * 删一级评论会级联软删它的回复，并按实际删除条数修正目标的内容评论数。
     *
     * @param commentId 评论ID
     */
    public void deleteCommentByAdmin(Long commentId);

    /**
     * 后台隐藏评论（举报成立时调用）
     *
     * 与删除的区别：不删行，只把 status 置 1，原文留作申诉复核；对外列表与评论数都不再包含它。
     * 隐藏一级评论会级联隐藏其全部回复，并按实际影响行数修正目标的内容评论数。
     *
     * 幂等：已经隐藏/已删除的评论返回 hidden=false，不重复扣减、不重复通知。
     *
     * @param commentId 评论ID
     * @return {hidden: 本次是否真的隐藏成功, userId: 评论作者, targetType: 所属内容类型,
     *          targetId: 所属内容ID, count: 该内容最新评论数}；评论不存在时 hidden=false
     */
    public Map<String, Object> hideCommentByAdmin(Long commentId);

    /**
     * 从通知定位评论（客户端点"评论/回复"通知时用）
     *
     * 一级评论按 comment_id desc 分页，这里算出目标评论所在页；
     * 回复会返回它所属的一级评论 rootId，客户端先展开父评论再滚动。
     * 评论已删除时 deleted=true，但仍返回原 targetType/targetId，供客户端停在内容页。
     *
     * @param commentId 评论ID
     * @param pageSize  客户端评论列表每页条数（默认 20，范围 1~100）
     * @return {commentId, targetType, targetId, rootId, rootIndex, pageNum, deleted}
     */
    public Map<String, Object> locateComment(Long commentId, Integer pageSize);
}
