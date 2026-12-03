package com.ruoyi.web.controller.creator;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.course.domain.Course;
import com.ruoyi.course.service.ICourseService;

/** 创作者中心-我的学习：只展示当前用户已购买/已加入课程。 */
@Controller
@RequestMapping("/creator/learning")
public class CreatorLearningController extends BaseController
{
    @Autowired
    private ICourseService courseService;

    @RequiresPermissions("creator:learning:view")
    @GetMapping()
    public String learning()
    {
        return "creator/learning/learning";
    }

    @RequiresPermissions("creator:learning:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list()
    {
        startPage();
        List<Course> list = courseService.selectMyCourses(ShiroUtils.getUserId());
        return getDataTable(list);
    }
}
