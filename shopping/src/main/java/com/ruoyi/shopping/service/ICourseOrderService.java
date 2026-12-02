package com.ruoyi.shopping.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.shopping.domain.ShopOrder;

/** 课程商城订单服务。 */
public interface ICourseOrderService
{
    ShopOrder createOrder(Long userId, Long courseId);

    Map<String, Object> mockPay(Long userId, Long orderId);

    Map<String, Object> adminPay(Long orderId, String operator);

    void cancelByUser(Long userId, Long orderId);

    void cancelByAdmin(Long orderId);

    List<ShopOrder> selectByUser(Long userId);

    ShopOrder selectByUserAndId(Long userId, Long orderId);

    List<ShopOrder> selectAdminList(ShopOrder query);

    ShopOrder selectById(Long orderId);
}
