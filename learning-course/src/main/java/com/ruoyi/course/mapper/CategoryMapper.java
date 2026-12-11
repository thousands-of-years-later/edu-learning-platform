package com.ruoyi.course.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.course.domain.Category;

/**
 * 类别信息 数据层
 *
 * @author edu
 */
public interface CategoryMapper
{
    /**
     * 查询类别列表
     *
     * @param category 类别信息（categoryType 必传，用于按模块隔离数据）
     * @return 类别集合
     */
    public List<Category> selectCategoryList(Category category);

    /**
     * 根据类别ID查询类别（只查未删除的）
     *
     * @param categoryId 类别ID
     * @return 类别信息
     */
    public Category selectCategoryById(Long categoryId);

    /**
     * 校验同一类别类型下名称是否唯一（只查未删除的）
     *
     * @param category 类别信息（categoryName、categoryType 必传）
     * @return 类别信息
     */
    public Category checkCategoryNameUnique(Category category);

    /**
     * 新增类别
     *
     * @param category 类别信息
     * @return 结果
     */
    public int insertCategory(Category category);

    /**
     * 修改类别
     *
     * @param category 类别信息
     * @return 结果
     */
    public int updateCategory(Category category);

    /**
     * 拖拽调整类别位置：只更新父级、层级、显示顺序，不改名称和类型。
     *
     * 与 updateCategory 分开，是因为 updateCategory 会走 applyParent 并禁止
     * 「有子类的二级类别改父级」，而拖拽恰好需要把二级类别连同三级子类一起
     * 移到另一个一级类别下。
     *
     * @param categoryId 类别ID
     * @param categoryType 类别类型（course/article，用于隔离模块）
     * @param parentId 新父级ID，0 表示一级
     * @param level 新层级
     * @param orderNum 新显示顺序
     * @param updateBy 更新人
     * @return 结果
     */
    public int updateCategoryPosition(@Param("categoryId") Long categoryId,
                                      @Param("categoryType") String categoryType,
                                      @Param("parentId") Long parentId,
                                      @Param("level") Integer level,
                                      @Param("orderNum") Integer orderNum,
                                      @Param("updateBy") String updateBy);

    /**
     * 批量逻辑删除类别
     *
     * @param categoryIds 需要删除的类别ID
     * @return 结果
     */
    public int deleteCategoryByIds(Long[] categoryIds);

    /**
     * 统计当前类别下未删除的子类别数量
     *
     * @param categoryId 类别ID
     * @param categoryType 类别类型
     * @return 子类别数量
     */
    public int countChildren(@Param("categoryId") Long categoryId, @Param("categoryType") String categoryType);

    /**
     * 查询当前类别及全部下级类别ID（用于按一级/二级目录筛选课程）
     *
     * @param categoryId 类别ID
     * @return 类别ID集合
     */
    public List<Long> selectCategoryAndDescendantIds(Long categoryId);

    /**
     * 统计某社区类别下未删除的帖子数量（含草稿与已下架）
     *
     * 这是刻意的跨模块 SQL：帖子实体在 learning-community，而本模块（learning-course）
     * 是 community 的依赖方，反向注入 IPostService 会形成循环依赖。
     * 这里只写一条纯 SQL 统计 learning_post，没有编译期依赖。
     * 注意：需要先执行过 sql/learning_post.sql，表不存在时本查询会报表不存在。
     *
     * @param categoryId 类别ID
     * @return 帖子数量
     */
    public int countPostByCategoryId(Long categoryId);
}
