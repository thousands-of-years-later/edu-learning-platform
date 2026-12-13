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

    /** 课程订单：创建 */
    public int insertCourseOrder(ShopOrder order);

    /** 课程订单：用户列表 */
    public List<ShopOrder> selectCourseOrdersByUser(@Param("userId") Long userId);

    /** 课程订单：用户详情 */
    public ShopOrder selectCourseOrderByUserAndId(@Param("userId") Long userId, @Param("orderId") Long orderId);

    /** 课程订单：后台详情 */
    public ShopOrder selectCourseOrderById(@Param("orderId") Long orderId);

    /** 课程订单：后台列表 */
    public List<ShopOrder> selectCourseOrderList(ShopOrder order);

    /** 课程订单：确认收款 */
    public int markCoursePaid(@Param("orderId") Long orderId, @Param("paymentMethod") String paymentMethod);

    /** 课程订单：取消 */
    public int cancelCourseOrder(@Param("orderId") Long orderId);

    /** 课程订单：按用户 + 合并结算批次号查询，并锁定批次内订单 */
    public List<ShopOrder> selectCourseOrdersByBatch(@Param("userId") Long userId,
                                                     @Param("payBatchNo") String payBatchNo);

    /** 课程订单：查询用户在指定课程上的待支付订单 */
    public List<ShopOrder> selectPendingCourseOrders(@Param("userId") Long userId,
                                                     @Param("courseIds") List<Long> courseIds);

    /** 课程订单：锁定课程行，串行化同一课程的下单，防止并发重复建单 */
    public Long lockCourseRow(@Param("courseId") Long courseId);

    /** 课程订单：查询待支付订单（加锁读，能读到并发事务已提交的最新数据） */
    public List<ShopOrder> selectPendingCourseOrdersForUpdate(@Param("userId") Long userId,
                                                              @Param("courseIds") List<Long> courseIds);
}
