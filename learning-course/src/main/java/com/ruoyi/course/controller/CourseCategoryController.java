package com.ruoyi.course.controller;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.apache.shiro.authz.annotation.RequiresRoles;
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
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.course.domain.Category;
import com.ruoyi.course.service.ICategoryDeleteRequestService;
import com.ruoyi.course.service.ICategoryService;

/**
 * 课程类别接口
 *
 * 与社区类别（CommunityCategoryController）共用同一张 learning_category 表，
 * 靠 category_type 隔离数据：本控制器只碰 category_type = 'course' 的数据。
 *
 * 页面模板位于 templates/course/category/ 下，菜单与按钮权限见
 * sql/learning_category_menu.sql。
 *
 * @author edu
 */
@Controller
@RequestMapping("/course/category")
public class CourseCategoryController extends BaseController
{
    /** 页面根路径，模板位于 templates/<prefix>/ 下 */
    private String prefix = "course/category";

    /** 本模块的类别类型，服务端常量，前端传入的 categoryType 一律被覆盖 */
    private static final String CATEGORY_TYPE = Category.TYPE_COURSE;

    @Autowired
    private ICategoryService categoryService;

    @Autowired
    private ICategoryDeleteRequestService categoryDeleteRequestService;

    /**
     * 课程类别列表页
     */
    @RequiresPermissions("course:category:view")
    @GetMapping()
    public String category()
    {
        return prefix + "/category";
    }

    /**
     * 新增课程类别页（从「新增子类」进入时带父级ID）
     */
    @RequiresPermissions("course:category:add")
    @GetMapping("/add/{parentId}")
    public String addChild(@PathVariable("parentId") Long parentId, ModelMap mmap)
    {
        mmap.put("parentId", parentId == null ? 0L : parentId);
        mmap.put("categories", selectParentOptions());
        return prefix + "/add";
    }

    /**
     * 新增课程类别页（默认新增一级）
     */
    @RequiresPermissions("course:category:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        mmap.put("parentId", 0L);
        mmap.put("categories", selectParentOptions());
        return prefix + "/add";
    }

    /**
     * 修改课程类别页
     */
    @RequiresPermissions("course:category:edit")
    @GetMapping("/edit/{categoryId}")
    public String edit(@PathVariable("categoryId") Long categoryId, ModelMap mmap)
    {
        mmap.put("category", categoryService.selectCategoryById(categoryId));
        mmap.put("categories", selectParentOptions());
        return prefix + "/edit";
    }

    /**
     * 可选父级：只列一级、二级，三级下不能再建子类
     */
    private List<Category> selectParentOptions()
    {
        Category query = new Category();
        query.setCategoryType(CATEGORY_TYPE);
        query.setStatus("0");
        List<Category> all = categoryService.selectCategoryList(query);
        List<Category> options = new java.util.ArrayList<>();
        for (Category item : all)
        {
            if (item.getLevel() != null && item.getLevel() < 3)
            {
                options.add(item);
            }
        }
        return options;
    }

    /**
     * 查询课程类别列表（树形表格）
     *
     * 树形表格要求返回数组本身，不能套 {total,rows}，否则 bootstrap-tree-table
     * 会把整个响应对象当成一行数据解析并报 parentId 为空。
     */
    @RequiresPermissions("course:category:view")
    @PostMapping("/list")
    @ResponseBody
    public List<Category> list(Category category)
    {
        category.setCategoryType(CATEGORY_TYPE);
        return categoryService.selectCategoryList(category);
    }

    @Log(title = "课程类别", businessType = BusinessType.EXPORT)
    @RequiresPermissions("course:category:export")
    @PostMapping("/export")
    @ResponseBody
    public AjaxResult export(Category category)
    {
        category.setCategoryType(CATEGORY_TYPE);
        List<Category> list = categoryService.selectCategoryList(category);
        ExcelUtil<Category> util = new ExcelUtil<Category>(Category.class);
        return util.exportExcel(list, "课程类别数据");
    }

    @RequiresPermissions("course:category:remove")
    @Log(title = "课程类别", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(categoryService.deleteCategoryByIds(ids, CATEGORY_TYPE));
    }

    /**
     * 新增保存课程类别
     */
    @RequiresPermissions("course:category:add")
    @Log(title = "课程类别", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@Validated Category category)
    {
        // 先强制类型，再做同类型下的重名校验
        category.setCategoryType(CATEGORY_TYPE);
        if (!categoryService.checkCategoryNameUnique(category))
        {
            return error("新增类别'" + category.getCategoryName() + "'失败，类别名称已存在");
        }
        category.setCreateBy(getLoginName());
        return toAjax(categoryService.insertCategory(category));
    }

    /**
     * 修改保存课程类别
     */
    @RequiresPermissions("course:category:edit")
    @Log(title = "课程类别", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@Validated Category category)
    {
        category.setCategoryType(CATEGORY_TYPE);
        if (!categoryService.checkCategoryNameUnique(category))
        {
            return error("修改类别'" + category.getCategoryName() + "'失败，类别名称已存在");
        }
        category.setUpdateBy(getLoginName());
        return toAjax(categoryService.updateCategory(category));
    }

    /**
     * 拖拽调整课程类别位置（仅管理员）。
     *
     * position：
     *   inside —— 二级拖入一级 / 三级拖入二级；
     *   before、after —— 同一父级下的同级子类排序；
     *   root —— 三级拖到空白处变成一级。
     */
    @RequiresRoles("admin")
    @Log(title = "课程类别", businessType = BusinessType.UPDATE)
    @PostMapping("/move")
    @ResponseBody
    public AjaxResult move(Long categoryId, Long targetId, String position)
    {
        categoryService.moveCategory(categoryId, targetId, position, CATEGORY_TYPE, getLoginName());
        return success("类别位置已调整");
    }

    /**
     * 课程表单内快速新增类别。
     *
     * 不挂 course:category:add 权限：只要能新增课程，就可以在缺少类别时直接补一个；
     * 层级、类型、三级上限仍由服务层统一校验，避免前端伪造 level。
     */
    @PostMapping("/quickAdd")
    @ResponseBody
    public AjaxResult quickAdd(String categoryName, Long parentId)
    {
        Category category = new Category();
        category.setCategoryName(categoryName);
        category.setCategoryType(CATEGORY_TYPE);
        category.setParentId(parentId == null ? 0L : parentId);
        category.setOrderNum(999);
        category.setStatus("0");
        category.setCreateBy(getLoginName());

        if (!categoryService.checkCategoryNameUnique(category))
        {
            return error("类别'" + category.getCategoryName() + "'已存在");
        }
        categoryService.insertCategory(category);
        return AjaxResult.success(category);
    }

    /**
     * 非管理员提交课程类别删除申请。
     *
     * 不直接删除，只写入待审核记录，由管理员在审核中心处理。
     */
    @RequiresPermissions("course:category:remove:request")
    @Log(title = "课程类别删除申请", businessType = BusinessType.INSERT)
    @PostMapping("/request/remove")
    @ResponseBody
    public AjaxResult requestRemove(Long categoryId, String reason)
    {
        categoryDeleteRequestService.submitRequest(categoryId, CATEGORY_TYPE, reason, getUserId(), getLoginName());
        return success("删除申请已提交，等待管理员审核");
    }

    /**
     * 管理员审核通过课程类别删除申请。
     */
    @RequiresPermissions("course:category:remove:audit")
    @Log(title = "课程类别删除审核", businessType = BusinessType.DELETE)
    @PostMapping("/request/approve")
    @ResponseBody
    public AjaxResult approveRequest(Long requestId, String remark)
    {
        categoryDeleteRequestService.approve(requestId, getLoginName(), remark);
        return success("已通过并删除该课程类别");
    }

    /**
     * 管理员驳回课程类别删除申请。
     */
    @RequiresPermissions("course:category:remove:audit")
    @Log(title = "课程类别删除审核", businessType = BusinessType.UPDATE)
    @PostMapping("/request/reject")
    @ResponseBody
    public AjaxResult rejectRequest(Long requestId, String remark)
    {
        categoryDeleteRequestService.reject(requestId, getLoginName(), remark);
        return success("已驳回该删除申请");
    }

    /**
     * 校验课程类别名称唯一性
     */
    @PostMapping("/checkCategoryNameUnique")
    @ResponseBody
    public boolean checkCategoryNameUnique(Category category)
    {
        category.setCategoryType(CATEGORY_TYPE);
        return categoryService.checkCategoryNameUnique(category);
    }
}
