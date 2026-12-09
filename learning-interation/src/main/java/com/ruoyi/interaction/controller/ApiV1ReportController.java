package com.ruoyi.interaction.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.api.ApiContext;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.interaction.service.IReportService;

/**
 * 举报 接口 v1（Token 认证，给小程序 / App 用）
 *
 * 三个接口：
 *   GET  /reasons   举报原因列表（渲染「举报原因（必选）」面板）
 *   POST /post      举报帖子
 *   POST /comment   举报评论
 *
 * 与 /api/v1/comment 一样：/api/v1/** 在 Shiro 里整体放行，真正的鉴权由 ApiTokenFilter 做，
 * 举报人一律从 ApiContext 取，绝不接受前端传 userId —— 否则谁都能冒名举报。
 *
 * 每个写接口都提供【表单】与【JSON】两个出口，靠 consumes 区分（与 ApiV1CommentController 一致）：
 * 小程序用 JSON，H5/接口调试用表单。
 *
 * 举报只写记录，不做任何内容处置：处置由管理员在后台「审核 → 举报审核」里决定。
 * 客户端拿到 reportId 只代表「已收到」，不代表「已判定违规」。
 *
 * @author edu
 */
@RestController
@RequestMapping("/api/v1/report")
public class ApiV1ReportController extends BaseController
{
    @Autowired
    private IReportService reportService;

    /**
     * 举报原因列表
     *
     * @return {reasons: [{code:"1", label:"广告引流"}, ...]}，按字典排序号返回，只含启用项
     */
    @GetMapping("/reasons")
    public AjaxResult reasons()
    {
        List<Map<String, String>> list = reportService.selectReasons();
        return AjaxResult.success().put("reasons", list);
    }

    /**
     * 举报帖子（表单）
     *
     * @param postId     帖子ID
     * @param reasonCode 原因编码（取自 /reasons）
     * @param detail     补充说明（选填，≤200 字）
     * @return {reportId: 举报记录ID}
     */
    @PostMapping("/post")
    public AjaxResult reportPost(Long postId, String reasonCode, String detail)
    {
        Long reportId = reportService.reportPost(ApiContext.getUserId(), postId, reasonCode, detail);
        AjaxResult ajax = AjaxResult.success("举报已提交，我们会尽快处理");
        ajax.put("reportId", reportId);
        return ajax;
    }

    /**
     * 举报帖子（JSON 请求体）
     *
     * @param body 请求体，字段同表单：postId、reasonCode、detail（选填）
     */
    @PostMapping(value = "/post", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult reportPostJson(@RequestBody Map<String, String> body)
    {
        String rawPostId = body.get("postId");
        Long postId = Convert.toLong(rawPostId);
        // Convert.toLong 对「有值但转不动」是无声返回 null 的，不挡掉会变成「帖子ID不能为空」，
        // 客户端拿到的提示对不上真实原因
        if (postId == null && StringUtils.isNotEmpty(rawPostId))
        {
            return AjaxResult.error("帖子ID不合法");
        }
        return reportPost(postId, body.get("reasonCode"), body.get("detail"));
    }

    /**
     * 举报评论（表单）
     *
     * @param commentId  评论ID
     * @param reasonCode 原因编码（取自 /reasons）
     * @param detail     补充说明（选填，≤200 字）
     * @return {reportId: 举报记录ID}
     */
    @PostMapping("/comment")
    public AjaxResult reportComment(Long commentId, String reasonCode, String detail)
    {
        Long reportId = reportService.reportComment(ApiContext.getUserId(), commentId, reasonCode, detail);
        AjaxResult ajax = AjaxResult.success("举报已提交，我们会尽快处理");
        ajax.put("reportId", reportId);
        return ajax;
    }

    /**
     * 举报评论（JSON 请求体）
     *
     * @param body 请求体，字段同表单：commentId、reasonCode、detail（选填）
     */
    @PostMapping(value = "/comment", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult reportCommentJson(@RequestBody Map<String, String> body)
    {
        String rawCommentId = body.get("commentId");
        Long commentId = Convert.toLong(rawCommentId);
        if (commentId == null && StringUtils.isNotEmpty(rawCommentId))
        {
            return AjaxResult.error("评论ID不合法");
        }
        return reportComment(commentId, body.get("reasonCode"), body.get("detail"));
    }
}
