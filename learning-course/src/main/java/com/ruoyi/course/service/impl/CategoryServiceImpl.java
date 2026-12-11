package com.ruoyi.course.service.impl;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.course.domain.Category;
import com.ruoyi.course.mapper.CategoryMapper;
import com.ruoyi.course.mapper.CourseMapper;
import com.ruoyi.course.service.ICategoryService;

/**
 * 类别信息 服务层处理
 *
 * @author edu
 */
@Service
public class CategoryServiceImpl implements ICategoryService
{
    @Autowired
    private CategoryMapper categoryMapper;

    /** 类别删除前要统计课程是否还在用，因此需要读课程表 */
    @Autowired
    private CourseMapper courseMapper;

    /**
     * 查询类别列表
     *
     * @param category 类别信息
     * @return 类别集合
     */
    @Override
    public List<Category> selectCategoryList(Category category)
    {
        return categoryMapper.selectCategoryList(category);
    }

    /**
     * 根据类别ID查询类别
     *
     * @param categoryId 类别ID
     * @return 类别信息
     */
    @Override
    public Category selectCategoryById(Long categoryId)
    {
        return categoryMapper.selectCategoryById(categoryId);
    }

    /**
     * 校验同一类别类型下类别名称是否唯一
     *
     * @param category 类别信息
     * @return 结果
     */
    @Override
    public boolean checkCategoryNameUnique(Category category)
    {
        // 重名校验发生在 insert/update 之前，这里必须先归一化名称，
        // 否则 " java " 会因为带空白查不到同名记录而绕过校验
        category.setCategoryName(StringUtils.trim(category.getCategoryName()));
        // 同名可以存在于不同父级下，因此唯一性按「类型 + 父级 + 名称」判断
        if (category.getParentId() == null)
        {
            category.setParentId(0L);
        }
        Long categoryId = StringUtils.isNull(category.getCategoryId()) ? -1L : category.getCategoryId();
        Category info = categoryMapper.checkCategoryNameUnique(category);
        if (StringUtils.isNotNull(info) && info.getCategoryId().longValue() != categoryId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 新增类别
     *
     * @param category 类别信息
     * @return 结果
     */
    @Override
    public int insertCategory(Category category)
    {
        // 去掉首尾空白，避免 " java " 与 "java" 被当成两个类别
        category.setCategoryName(trimCategoryName(category.getCategoryName()));
        applyParent(category);
        return categoryMapper.insertCategory(category);
    }

    /**
     * 修改类别
     *
     * @param category 类别信息
     * @return 结果
     */
    @Override
    public int updateCategory(Category category)
    {
        category.setCategoryName(trimCategoryName(category.getCategoryName()));
        Category old = categoryMapper.selectCategoryById(category.getCategoryId());
        if (StringUtils.isNull(old))
        {
            throw new ServiceException("类别不存在或已被删除");
        }
        // 类别类型是数据隔离的根，不允许通过修改接口把类别搬到另一个模块
        if (!StringUtils.equals(old.getCategoryType(), category.getCategoryType()))
        {
            throw new ServiceException("不允许修改类别类型");
        }
        Long newParentId = category.getParentId() == null ? 0L : category.getParentId();
        Long oldParentId = old.getParentId() == null ? 0L : old.getParentId();
        // 有子节点的类别如果改父级，子节点层级会整体漂移；三级结构下直接禁止，先处理子节点
        if (!newParentId.equals(oldParentId) && categoryMapper.countChildren(category.getCategoryId(), category.getCategoryType()) > 0)
        {
            throw new ServiceException("该类别下还有子类别，请先删除或移走子类别后再调整父级");
        }
        applyParent(category);
        return categoryMapper.updateCategory(category);
    }

    /**
     * 拖拽调整类别位置。
     *
     * 规则（只允许这四种，其余由控制层/前端提示“该操作无效”）：
     * 1. 三级拖到空白处 -> 变成一级；
     * 2. 二级拖到另一个一级里 -> 仍是二级，原有三级子类不动；
     * 3. 三级拖到另一个二级里 -> 仍是三级；
     * 4. 同一个父级下的同级子类，拖到兄弟节点的上/下方 -> 互换顺序。
     *
     * 一级类别不支持拖拽排序，也不能被拖进别的类别。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void moveCategory(Long categoryId, Long targetId, String position, String categoryType, String updateBy)
    {
        if (categoryId == null)
        {
            throw new ServiceException("缺少要移动的类别");
        }
        if (StringUtils.isEmpty(position))
        {
            throw new ServiceException("缺少拖拽方式");
        }

        Category source = categoryMapper.selectCategoryById(categoryId);
        if (StringUtils.isNull(source))
        {
            throw new ServiceException("类别不存在或已被删除");
        }
        if (!StringUtils.equals(categoryType, source.getCategoryType()))
        {
            throw new ServiceException("类别不属于当前模块，不能移动");
        }

        Long sourceParentId = source.getParentId() == null ? 0L : source.getParentId();

        // 三级 -> 空白：变成一级
        if ("root".equals(position))
        {
            if (source.getLevel() == null || source.getLevel().intValue() != 3)
            {
                throw new ServiceException("该操作无效：只有三级类别可以拖到空白处变为一级类别");
            }
            ensureNameUnique(source, 0L, categoryType);
            int orderNum = nextOrderNum(0L, categoryType);
            categoryMapper.updateCategoryPosition(categoryId, categoryType, 0L, 1, orderNum, updateBy);
            return;
        }

        if (targetId == null)
        {
            throw new ServiceException("缺少目标类别");
        }
        Category target = categoryMapper.selectCategoryById(targetId);
        if (StringUtils.isNull(target))
        {
            throw new ServiceException("目标类别不存在或已被删除");
        }
        if (!StringUtils.equals(categoryType, target.getCategoryType()))
        {
            throw new ServiceException("目标类别不属于当前模块，不能移动");
        }
        if (categoryId.equals(targetId))
        {
            throw new ServiceException("该操作无效：不能拖到自己身上");
        }
        if (isDescendant(targetId, categoryId))
        {
            throw new ServiceException("该操作无效：不能拖到自己的下级");
        }

        // 放入目标类别：二级进一级，三级进二级
        if ("inside".equals(position))
        {
            int newLevel;
            if (source.getLevel() != null && source.getLevel().intValue() == 2
                    && target.getLevel() != null && target.getLevel().intValue() == 1)
            {
                newLevel = 2;
            }
            else if (source.getLevel() != null && source.getLevel().intValue() == 3
                    && target.getLevel() != null && target.getLevel().intValue() == 2)
            {
                newLevel = 3;
            }
            else
            {
                throw new ServiceException("该操作无效：二级类别只能拖入一级类别，三级类别只能拖入二级类别");
            }

            if (targetId.equals(sourceParentId))
            {
                throw new ServiceException("该类别已经在目标父级下");
            }

            ensureNameUnique(source, targetId, categoryType);
            int orderNum = nextOrderNum(targetId, categoryType);
            categoryMapper.updateCategoryPosition(categoryId, categoryType, targetId, newLevel, orderNum, updateBy);
            return;
        }

        // 同级子类排序：必须同父级、同层级，且父级不是根
        if ("before".equals(position) || "after".equals(position))
        {
            if (source.getLevel() == null || target.getLevel() == null
                    || source.getLevel().intValue() != target.getLevel().intValue())
            {
                throw new ServiceException("该操作无效：只有同一层级的同级类别可以拖拽排序");
            }
            Long targetParentId = target.getParentId() == null ? 0L : target.getParentId();
            if (!sourceParentId.equals(targetParentId))
            {
                throw new ServiceException("该操作无效：只有同一个父级下的子类别可以拖拽互换位置");
            }
            if (sourceParentId.longValue() == 0L)
            {
                throw new ServiceException("该操作无效：一级类别不支持拖拽排序");
            }
            reorderSiblings(source, target, position, categoryType, updateBy);
            return;
        }

        throw new ServiceException("该操作无效：不支持的拖拽方式");
    }

    /**
     * 同级排序：按当前顺序取出所有兄弟节点，摘掉被拖节点后插到目标前/后，再统一重排 order_num。
     */
    private void reorderSiblings(Category source, Category target, String position, String categoryType, String updateBy)
    {
        Long parentId = source.getParentId() == null ? 0L : source.getParentId();
        Category query = new Category();
        query.setCategoryType(categoryType);
        query.setParentId(parentId);
        List<Category> siblings = categoryMapper.selectCategoryList(query);

        List<Category> ordered = new ArrayList<>();
        for (Category item : siblings)
        {
            if (!item.getCategoryId().equals(source.getCategoryId()))
            {
                ordered.add(item);
            }
        }

        int targetIndex = -1;
        for (int i = 0; i < ordered.size(); i++)
        {
            if (ordered.get(i).getCategoryId().equals(target.getCategoryId()))
            {
                targetIndex = i;
                break;
            }
        }
        if (targetIndex < 0)
        {
            throw new ServiceException("目标类别不在同一父级下，无法排序");
        }
        if ("after".equals(position))
        {
            targetIndex++;
        }
        ordered.add(targetIndex, source);

        for (int i = 0; i < ordered.size(); i++)
        {
            Category item = ordered.get(i);
            categoryMapper.updateCategoryPosition(item.getCategoryId(), categoryType,
                    parentId, source.getLevel(), i + 1, updateBy);
        }
    }

    /**
     * 目标父级下不能有同名类别，否则拖过去会出现两个同名节点。
     */
    private void ensureNameUnique(Category source, Long parentId, String categoryType)
    {
        Category probe = new Category();
        probe.setCategoryId(source.getCategoryId());
        probe.setCategoryName(source.getCategoryName());
        probe.setParentId(parentId);
        probe.setCategoryType(categoryType);
        if (!checkCategoryNameUnique(probe))
        {
            throw new ServiceException("目标父级下已存在同名类别“" + source.getCategoryName() + "”");
        }
    }

    /**
     * 追加到兄弟节点末尾。
     */
    private int nextOrderNum(Long parentId, String categoryType)
    {
        Category query = new Category();
        query.setCategoryType(categoryType);
        query.setParentId(parentId);
        List<Category> siblings = categoryMapper.selectCategoryList(query);
        int max = 0;
        for (Category item : siblings)
        {
            if (item.getOrderNum() != null && item.getOrderNum().intValue() > max)
            {
                max = item.getOrderNum().intValue();
            }
        }
        return max + 1;
    }

    /**
     * 判断 nodeId 是否在 ancestorId 的下级链路上。
     */
    private boolean isDescendant(Long nodeId, Long ancestorId)
    {
        Long cursor = nodeId;
        int guard = 0;
        while (cursor != null && cursor.longValue() != 0L && guard++ < 20)
        {
            if (cursor.equals(ancestorId))
            {
                return true;
            }
            Category current = categoryMapper.selectCategoryById(cursor);
            if (StringUtils.isNull(current))
            {
                break;
            }
            cursor = current.getParentId();
        }
        return false;
    }

    /**
     * 批量逻辑删除类别
     *
     * @param ids 需要删除的数据ID
     * @param categoryType 当前模块的类别类型，用于防止跨模块删除
     * @return 结果
     */
    @Override
    public int deleteCategoryByIds(String ids, String categoryType)
    {
        Long[] categoryIds = Convert.toLongArray(ids);
        // 空串会被 Convert 转成空数组，<foreach> 将拼出 in () 造成 SQL 语法错误，必须拦截
        if (categoryIds == null || categoryIds.length == 0)
        {
            throw new ServiceException("未选择要删除的类别数据");
        }
        for (Long categoryId : categoryIds)
        {
            Category category = categoryMapper.selectCategoryById(categoryId);
            if (StringUtils.isNull(category))
            {
                throw new ServiceException(String.format("类别ID[%s]不存在或已被删除", categoryId));
            }
            // 越权保护：课程类别页面不能删除社区类别（反之亦然）
            if (!StringUtils.equals(categoryType, category.getCategoryType()))
            {
                throw new ServiceException(String.format("类别[%s]不属于当前模块，不能删除", category.getCategoryName()));
            }
            if (categoryMapper.countChildren(categoryId, categoryType) > 0)
            {
                throw new ServiceException(String.format("类别[%s]下还有子类别,不能删除", category.getCategoryName()));
            }
            if (countContentByCategoryId(categoryId, categoryType) > 0)
            {
                throw new ServiceException(String.format("%1$s已关联内容,不能删除", category.getCategoryName()));
            }
        }
        return categoryMapper.deleteCategoryByIds(categoryIds);
    }

    /**
     * 统计该类别下已关联的内容数量（课程/文章）
     *
     * course 类型统计 learning_course；article 类型统计 learning_post（含草稿、已下架，
     * 否则草稿会被「删除类别」带走）。帖子实体属于 learning-community 模块，
     * 本模块是它的依赖方，反向注入会形成循环依赖，所以统计 SQL 直接写在 CategoryMapper 里。
     *
     * @param categoryId 类别ID
     * @param categoryType 类别类型
     * @return 关联内容数量
     */
    @Override
    public int countContentByCategoryId(Long categoryId, String categoryType)
    {
        if (Category.TYPE_COURSE.equals(categoryType))
        {
            return courseMapper.countCourseByCategoryId(categoryId);
        }
        if (Category.TYPE_ARTICLE.equals(categoryType))
        {
            return categoryMapper.countPostByCategoryId(categoryId);
        }
        return 0;
    }

    /**
     * 根据父级计算层级，并校验层级上限与父子关系合法性
     *
     * 一级 parentId=0，二级 parentId=一级ID，三级 parentId=二级ID。
     * 层级由服务端计算，不信任表单提交的 level，避免前端伪造出四级节点。
     *
     * @param category 类别信息
     */
    private void applyParent(Category category)
    {
        Long parentId = category.getParentId() == null ? 0L : category.getParentId();
        category.setParentId(parentId);

        if (parentId == 0L)
        {
            category.setLevel(1);
            return;
        }

        if (category.getCategoryId() != null && parentId.equals(category.getCategoryId()))
        {
            throw new ServiceException("父级类别不能选择自己");
        }

        Category parent = categoryMapper.selectCategoryById(parentId);
        if (StringUtils.isNull(parent))
        {
            throw new ServiceException("父级类别不存在或已被删除");
        }
        if (!StringUtils.equals(category.getCategoryType(), parent.getCategoryType()))
        {
            throw new ServiceException("父级类别不属于当前模块");
        }
        if (parent.getLevel() == null || parent.getLevel() >= 3)
        {
            throw new ServiceException("课程类别最多三级，三级类别下不能再建子类别");
        }

        // 防止把节点挂到自己的后代下面形成环
        Long cursor = parent.getParentId();
        while (cursor != null && cursor != 0L)
        {
            if (category.getCategoryId() != null && cursor.equals(category.getCategoryId()))
            {
                throw new ServiceException("父级类别不能选择自己的下级");
            }
            Category ancestor = categoryMapper.selectCategoryById(cursor);
            if (StringUtils.isNull(ancestor))
            {
                break;
            }
            cursor = ancestor.getParentId();
        }

        category.setLevel(parent.getLevel() + 1);
    }

    /**
     * 类别名称去空白，并兜底拦截空值
     *
     * @param categoryName 类别名称
     * @return 处理后的类别名称
     */
    private String trimCategoryName(String categoryName)
    {
        String name = StringUtils.trim(categoryName);
        if (StringUtils.isEmpty(name))
        {
            throw new ServiceException("类别名称不能为空");
        }
        return name;
    }
}
