package com.ruoyi.community.controller;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.community.domain.AuditItem;
import com.ruoyi.community.service.IAuditService;

/**
 * 审核中心：课程审核 + 帖子审核合并入口。
 *
 * 列表把两类内容统一成 PENDING / APPROVED / REJECTED，
 * 审核动作仍复用原有接口：
 *   · 课程：/course/audit/approve、/course/audit/reject
 *   · 帖子：/community/post/audit/{postId}、/community/post/audit
 *
 * @author edu
 */
@Controller
@RequestMapping("/audit")
public class AuditCenterController extends BaseController
{
    @Autowired
    private IAuditService auditService;

    @RequiresPermissions("audit:center:view")
    @GetMapping()
    public String center(ModelMap mmap)
    {
        mmap.put("canAuditCourse", ShiroUtils.getSubject().isPermitted("course:audit:approve"));
        mmap.put("canAuditPost", ShiroUtils.getSubject().isPermitted("community:post:audit"));
        mmap.put("canAuditCategory", ShiroUtils.getSubject().isPermitted("course:category:remove:audit"));
        return "audit/center";
    }

    @RequiresPermissions("audit:center:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(AuditItem item)
    {
        startPage();
        List<AuditItem> list = auditService.selectAuditList(item);
        return getDataTable(list);
    }
}
