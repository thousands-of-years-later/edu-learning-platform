package com.ruoyi.interaction.controller;

import java.util.Map;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.interaction.domain.Report;
import com.ruoyi.interaction.service.IReportService;

/**
 * 举报审核（后台）
 *
 * 入口挂在「审核」页的第二个页签（templates/audit/report.html），
 * 不新增侧栏菜单，和「课程审核 / 帖子审核」合并进同一个审核入口，避免侧栏越加越长。
 *
 * 三个动作：
 *   GET  /audit/report          举报列表页
 *   POST /audit/report/list     列表数据（按状态 / 类型 / 关键词筛选）
 *   POST /audit/report/handle   处理：approve = 举报成立（下架帖子 / 隐藏评论），reject = 驳回
 *
 * 权限：audit:report:view / list / handle，只授 admin（与审核中心一致）。
 * 处置结果会写 learning_notification（type=6），通知被处理的作者。
 *
 * @author edu
 */
@Controller
@RequestMapping("/audit/report")
public class ReportAuditController extends BaseController
{
    @Autowired
    private IReportService reportService;

    @RequiresPermissions("audit:report:view")
    @GetMapping()
    public String report(ModelMap mmap)
    {
        // 没处理权限的人也要能看列表（只读），按钮由页面按这个标记隐藏
        mmap.put("canHandle", ShiroUtils.getSubject().isPermitted("audit:report:handle"));
        return "audit/report";
    }

    @RequiresPermissions("audit:report:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(Report query)
    {
        startPage();
        return getDataTable(reportService.selectReportList(query));
    }

    /**
     * 处理举报
     *
     * @param reportId 举报ID
     * @param action   approve = 举报成立；reject = 驳回
     * @param remark   处理备注（可空，≤200 字）
     * @return {targetState: offline/hidden/already_offline/already_hidden/unchanged, notified: true/false}
     */
    @Log(title = "举报审核", businessType = BusinessType.UPDATE)
    @RequiresPermissions("audit:report:handle")
    @PostMapping("/handle")
    @ResponseBody
    public AjaxResult handle(Long reportId, String action, String remark)
    {
        Map<String, Object> result = reportService.handle(reportId, action, remark, getUserId());
        AjaxResult ajax = AjaxResult.success("处理完成");
        ajax.put("targetState", result.get("targetState"));
        ajax.put("notified", result.get("notified"));
        return ajax;
    }
}
