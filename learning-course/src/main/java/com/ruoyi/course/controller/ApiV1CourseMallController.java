package com.ruoyi.course.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.course.domain.Course;
import com.ruoyi.course.service.ICourseService;

/** 课程商城商品列表（Token 认证）。 */
@RestController
@RequestMapping("/api/v1/mall/course")
public class ApiV1CourseMallController extends BaseController
{
    @Autowired
    private ICourseService courseService;

    @GetMapping("/list")
    public TableDataInfo list(Course course)
    {
        courseService.checkSortBy(course);
        course.setStatus("0");
        course.setAuditStatus(Course.AUDIT_APPROVED);
        startPage();
        List<Course> list = courseService.selectCourseList(course);
        return getDataTable(list);
    }
}
