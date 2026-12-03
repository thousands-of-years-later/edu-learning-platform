package com.ruoyi.course.controller;

import java.util.Date;
import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.course.domain.Course;
import com.ruoyi.course.service.ICourseService;

/** 课程审核（管理员）。 */
@Controller
@RequestMapping("/course/audit")
public class CourseAuditController extends BaseController
{
    @Autowired
    private ICourseService courseService;

    @RequiresPermissions("course:audit:view")
    @GetMapping()
    public String audit()
    {
        // 课程审核已并入统一审核中心；旧入口保留跳转，避免书签落到过期页面
        return "redirect:/audit";
    }

    @RequiresPermissions("course:audit:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(Course course)
    {
        course.setAuditStatus(Course.AUDIT_PENDING);
        startPage();
        List<Course> list = courseService.selectCourseList(course);
        return getDataTable(list);
    }

    @RequiresPermissions("course:audit:approve")
    @Log(title = "课程审核", businessType = BusinessType.UPDATE)
    @PostMapping("/approve")
    @ResponseBody
    public AjaxResult approve(Long courseId)
    {
        return review(courseId, Course.AUDIT_APPROVED, null);
    }

    @RequiresPermissions("course:audit:reject")
    @Log(title = "课程审核", businessType = BusinessType.UPDATE)
    @PostMapping("/reject")
    @ResponseBody
    public AjaxResult reject(Long courseId, String remark)
    {
        if (StringUtils.isEmpty(remark))
        {
            return error("请填写驳回原因");
        }
        return review(courseId, Course.AUDIT_REJECTED, remark);
    }

    private AjaxResult review(Long courseId, String status, String remark)
    {
        Course course = courseService.selectCourseById(courseId);
        if (course == null)
        {
            throw new ServiceException("课程不存在或已被删除");
        }
        if (!Course.AUDIT_PENDING.equals(course.getAuditStatus()))
        {
            return error("课程不在待审核状态，请刷新后重试");
        }
        course.setAuditStatus(status);
        course.setAuditRemark(remark);
        course.setAuditBy(getLoginName());
        course.setAuditTime(new Date());
        courseService.updateCourse(course);
        return success(Course.AUDIT_APPROVED.equals(status) ? "审核通过" : "已驳回");
    }
}
