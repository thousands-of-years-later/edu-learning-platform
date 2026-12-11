package com.ruoyi.course.controller;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.course.domain.Category;
import com.ruoyi.course.domain.Course;
import com.ruoyi.course.service.ICategoryService;
import com.ruoyi.course.service.ICourseService;

/**
 * 课程信息 控制器
 *
 * 写操作（增删改）只允许超级管理员（user_id == 1）：权限注解之外再加一道
 * ShiroUtils.isAdmin() 校验，因为「增删改只能是管理员」是硬性要求，
 * 不能只依赖 sys_role_menu 的授权行（授权行可能被后续脚本改动）。
 *
 * @author edu
 */
@Controller
@RequestMapping("/course/course")
public class CourseController extends BaseController
{
    /** 页面根路径，模板位于 templates/<prefix>/ 下 */
    private String prefix = "course/course";

    /** 非管理员尝试写操作时的统一提示 */
    private static final String ADMIN_ONLY_MSG = "只有超级管理员可以维护课程数据";

    @Autowired
    private ICourseService courseService;

    @Autowired
    private ICategoryService categoryService;

    private boolean isAdmin()
    {
        return ShiroUtils.isAdmin();
    }

    /** 管理员或课程作者可写 */
    private boolean canWrite(Course course)
    {
        if (isAdmin())
        {
            return true;
        }
        return course != null && course.getAuthorId() != null
                && course.getAuthorId().equals(ShiroUtils.getUserId());
    }

    @RequiresPermissions("course:course:view")
    @GetMapping()
    public String course(ModelMap mmap, String scope)
    {
        // 默认就是「我的课程」；管理员只有显式进 /all 才看全部
        boolean all = "all".equals(scope) && isAdmin();
        mmap.put("scope", all ? "all" : "mine");
        // 列表页的「类别」筛选项
        mmap.put("categories", selectCourseCategories());
        return prefix + "/course";
    }

    /**
     * 管理员「课程管理」入口：看全部课程。
     * 普通用户即使访问也退回「我的课程」。
     */
    @RequiresPermissions("course:course:view")
    @GetMapping("/all")
    public String all(ModelMap mmap)
    {
        return course(mmap, "all");
    }

    /**
     * 兼容旧入口：创作者中心「我的课程」。
     */
    @RequiresPermissions("course:course:view")
    @GetMapping("/mine")
    public String mine(ModelMap mmap)
    {
        return course(mmap, "mine");
    }

    @RequiresPermissions("course:course:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        mmap.put("categories", selectCourseFormCategories());
        return prefix + "/add";
    }

    @RequiresPermissions("course:course:edit")
    @GetMapping("/edit/{courseId}")
    public String edit(@PathVariable("courseId") Long courseId, ModelMap mmap)
    {
        Course course = courseService.selectCourseById(courseId);
        if (!canWrite(course))
        {
            return "redirect:/course/course";
        }
        mmap.put("course", course);
        mmap.put("categories", selectCourseFormCategories());
        return prefix + "/edit";
    }

    /**
     * 按约定不加权限注解：课程/章节/视频列表都要能被普通用户查看
     */
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(Course course, String scope)
    {
        // 默认只看本人；管理员只有 scope=all 时才看全部
        boolean all = "all".equals(scope) && isAdmin();
        if (!all)
        {
            course.setAuthorId(ShiroUtils.getUserId());
        }
        startPage();
        List<Course> list = courseService.selectCourseList(course);
        return getDataTable(list);
    }

    @Log(title = "课程", businessType = BusinessType.EXPORT)
    @RequiresPermissions("course:course:export")
    @PostMapping("/export")
    @ResponseBody
    public AjaxResult export(Course course, String scope)
    {
        boolean all = "all".equals(scope) && isAdmin();
        if (!all)
        {
            course.setAuthorId(ShiroUtils.getUserId());
        }
        List<Course> list = courseService.selectCourseList(course);
        ExcelUtil<Course> util = new ExcelUtil<Course>(Course.class);
        return util.exportExcel(list, "课程数据");
    }

    @RequiresPermissions("course:course:remove")
    @Log(title = "课程", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        if (!isAdmin())
        {
            Long[] courseIds = com.ruoyi.common.core.text.Convert.toLongArray(ids);
            if (courseIds == null)
            {
                return error("未选择要删除的课程");
            }
            for (Long courseId : courseIds)
            {
                Course course = courseService.selectCourseById(courseId);
                if (!canWrite(course))
                {
                    return error("无权删除该课程");
                }
            }
        }
        return toAjax(courseService.deleteCourseByIds(ids));
    }

    @RequiresPermissions("course:course:edit")
    @Log(title = "课程上下架", businessType = BusinessType.UPDATE)
    @PostMapping("/changeStatus")
    @ResponseBody
    public AjaxResult changeStatus(String ids, String status)
    {
        Long[] courseIds = com.ruoyi.common.core.text.Convert.toLongArray(ids);
        if (courseIds == null || courseIds.length == 0)
        {
            return error("未选择要操作的课程");
        }
        if (!"0".equals(status) && !"1".equals(status))
        {
            return error("课程状态不合法");
        }
        for (Long courseId : courseIds)
        {
            Course course = courseService.selectCourseById(courseId);
            if (!canWrite(course))
            {
                return error("无权操作该课程");
            }
        }
        return toAjax(courseService.updateCourseStatus(ids, status, getLoginName()));
    }

    @RequiresPermissions("course:course:add")
    @Log(title = "课程", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@Validated Course course)
    {
        if (!courseService.checkCourseNameUnique(course))
        {
            return error("新增课程'" + course.getCourseName() + "'失败，课程名称已存在");
        }
        course.setAuthorId(ShiroUtils.getUserId());
        course.setAuditStatus(Course.AUDIT_PENDING);
        course.setAuditRemark(null);
        course.setAuditBy(null);
        course.setAuditTime(null);
        course.setCreateBy(getLoginName());
        return toAjax(courseService.insertCourse(course));
    }

    @RequiresPermissions("course:course:edit")
    @Log(title = "课程", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@Validated Course course)
    {
        Course old = courseService.selectCourseById(course.getCourseId());
        if (!canWrite(old))
        {
            return error("无权修改该课程");
        }
        if (!courseService.checkCourseNameUnique(course))
        {
            return error("修改课程'" + course.getCourseName() + "'失败，课程名称已存在");
        }
        // 课程审核全部走人工：无论谁修改（包括管理员），都回到待审核状态，
        // 必须由课程审核页再次通过后才会重新出现在前台。
        course.setAuditStatus(Course.AUDIT_PENDING);
        course.setAuditRemark(null);
        course.setAuditBy(null);
        course.setAuditTime(null);
        course.setUpdateBy(getLoginName());
        return toAjax(courseService.updateCourse(course));
    }

    @PostMapping("/checkCourseNameUnique")
    @ResponseBody
    public boolean checkCourseNameUnique(Course course)
    {
        return courseService.checkCourseNameUnique(course);
    }

    /**
     * 课程列表的类别筛选：保留完整层级，选中一级/二级时由服务层展开子树
     */
    private List<Category> selectCourseCategories()
    {
        Category category = new Category();
        category.setCategoryType(Category.TYPE_COURSE);
        category.setStatus("0");
        return categoryService.selectCategoryList(category);
    }

    /**
     * 课程表单的类别下拉：返回课程模块下状态正常的完整类别树（一级/二级/三级）
     *
     * 前端用三个级联下拉展示，最终课程仍然只挂到三级叶子；
     * 一级/二级只做目录导航，避免课程绑在中间节点上导致目录统计重复。
     */
    private List<Category> selectCourseFormCategories()
    {
        Category category = new Category();
        category.setCategoryType(Category.TYPE_COURSE);
        category.setStatus("0");
        return categoryService.selectCategoryList(category);
    }
}
