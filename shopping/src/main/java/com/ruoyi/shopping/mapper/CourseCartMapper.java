package com.ruoyi.shopping.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.shopping.domain.LearningCart;

/** 课程购物车 数据层。 */
public interface CourseCartMapper
{
    /** 我的购物车（带课程当前名称/封面/价格/状态/是否已拥有） */
    List<LearningCart> selectCartItems(@Param("userId") Long userId);

    /** 加购；uk_user_course 冲突时抛 DuplicateKeyException */
    int insertCart(LearningCart cart);

    /** 移出购物车（幂等） */
    int deleteByUserAndCourse(@Param("userId") Long userId, @Param("courseId") Long courseId);

    /** 清空购物车（幂等） */
    int deleteByUser(@Param("userId") Long userId);

    /** 支付成功后删除本批次课程 */
    int deleteByUserAndCourses(@Param("userId") Long userId, @Param("courseIds") List<Long> courseIds);
}
