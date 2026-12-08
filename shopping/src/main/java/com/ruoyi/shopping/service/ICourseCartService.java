package com.ruoyi.shopping.service;

import java.util.List;
import java.util.Map;

/** 课程购物车与多课合并结算服务。 */
public interface ICourseCartService
{
    /** 我的购物车：items / count / validCount / totalAmount */
    Map<String, Object> list(Long userId);

    /** 加入购物车：courseId / alreadyExists */
    Map<String, Object> add(Long userId, Long courseId);

    /** 移出购物车（幂等） */
    void remove(Long userId, Long courseId);

    /** 清空购物车（幂等） */
    void clear(Long userId);

    /** 确认订单页数据：items / count / totalAmount / payAmount，不落订单 */
    Map<String, Object> confirm(Long userId, List<Long> courseIds);

    /** 多课结算：payBatchNo / totalAmount / orders */
    Map<String, Object> checkout(Long userId, List<Long> courseIds);

    /** 按批次模拟支付 */
    Map<String, Object> mockPayBatch(Long userId, String payBatchNo);
}
