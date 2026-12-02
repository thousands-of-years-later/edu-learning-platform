package com.ruoyi.shopping.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.shopping.domain.ShopOrder;

/**
 * 积分商城-兑换记录 数据层
 *
 * 只有查询和新增：兑换记录不可修改、不可删除。
 *
 * @author edu
 */
public interface ShopOrderMapper
{
    /**
     * 后台兑换记录列表（含用户昵称，分页由控制器 startPage() 驱动）
     */
    public List<ShopOrder> selectShopOrderList(ShopOrder order);

    /**
     * 某个用户的兑换记录（用户端「我的兑换」）
     */
    public List<ShopOrder> selectByUser(@Param("userId") Long userId);

    /**
     * 新增兑换记录，回填 orderId（用于积分流水 ref_id）
     */
    public int insertShopOrder(ShopOrder order);

    /**
     * 付费商城后台订单列表（只查 CASH）
     */
    public List<ShopOrder> selectMallOrderList(ShopOrder order);

    public ShopOrder selectMallOrderById(Long orderId);

    public ShopOrder selectMallOrderByUserAndId(@Param("userId") Long userId, @Param("orderId") Long orderId);

    public List<ShopOrder> selectMallOrdersByUser(@Param("userId") Long userId, @Param("status") String status);

    public int insertCashOrder(ShopOrder order);

    public int markPaid(@Param("orderId") Long orderId, @Param("paymentMethod") String paymentMethod);

    public int shipOrder(@Param("orderId") Long orderId,
                         @Param("shippingCompany") String shippingCompany,
                         @Param("trackingNo") String trackingNo);

    public int completeOrder(@Param("orderId") Long orderId);

    public int cancelOrder(@Param("orderId") Long orderId);
}
