package com.ruoyi.shopping.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.shopping.domain.ShopOrder;

/**
 * 付费商城订单服务。
 *
 * 与积分兑换共用 learning_shop_order，order_type 固定为 CASH。
 */
public interface IMallOrderService
{
    /** 后台现金订单列表 */
    List<ShopOrder> selectMallOrderList(ShopOrder order);

    /** 后台按ID查现金订单 */
    ShopOrder selectMallOrderById(Long orderId);

    /** 用户端我的现金订单 */
    List<ShopOrder> selectMallOrdersByUser(Long userId, String status);

    /** 用户端订单详情（必须属于当前用户） */
    ShopOrder selectMallOrderByUserAndId(Long userId, Long orderId);

    /** 创建现金订单（待付款，不扣库存） */
    Map<String, Object> createOrder(Long userId, Long productId, Integer quantity, Long addressId);

    /** 用户模拟支付（仅 mock 模式）；管理员确认收款用 adminPay */
    Map<String, Object> mockPay(Long userId, Long orderId);

    /** 管理员确认收款（线下） */
    Map<String, Object> adminPay(Long orderId, String operator);

    /** 管理员发货 */
    void ship(Long orderId, String shippingCompany, String trackingNo);

    /** 管理员完成 */
    void complete(Long orderId);

    /** 用户取消待付款订单 */
    void cancelByUser(Long userId, Long orderId);

    /** 管理员取消待付款订单 */
    void cancelByAdmin(Long orderId);
}
