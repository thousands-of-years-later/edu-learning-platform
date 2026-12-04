package com.ruoyi.shopping.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 积分商城-兑换记录 learning_shop_order
 *
 * 只增不改：兑换成功即扣积分、扣库存并生成唯一兑换码。
 * 不存收货地址、不存配送/核销状态（需求明确不做配送）。
 * product_name / cover_url / points_cost 是下单快照，商品后续改名或删除不影响历史记录。
 *
 * @author edu
 */
public class ShopOrder implements Serializable
{
    private static final long serialVersionUID = 1L;

    public static final String TYPE_POINTS = "POINTS";
    public static final String TYPE_CASH = "CASH";

    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_PENDING_PAYMENT = "PENDING_PAYMENT";
    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_SHIPPED = "SHIPPED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    /** 兑换记录ID */
    private Long orderId;

    /** 统一业务订单号 */
    private String orderNo;

    /** 合并结算批次号（仅课程购物车多课结算写入，单课订单为 null） */
    private String payBatchNo;

    /** 订单类型：POINTS 积分 / CASH 现金 */
    private String orderType;

    /** 订单状态 */
    private String orderStatus;

    /** 卖家用户ID（课程订单） */
    private Long sellerId;

    /** 卖家昵称 */
    private String sellerName;

    /** 商品来源：SHOP 积分商品 / MALL 现金商品 */
    private String productSource;

    /** 兑换码（积分订单） */
    private String redemptionCode;

    /** 用户ID（sys_user.user_id） */
    private Long userId;

    /** 用户昵称（后台列表展示字段，非本表列） */
    private String userName;

    /** 商品ID */
    private Long productId;

    /** 商品名称快照 */
    private String productName;

    /** 商品封面快照 */
    private String coverUrl;

    /** 消耗积分快照 */
    private Integer pointsCost;

    /** 现金金额 */
    private BigDecimal payAmount;

    /** 购买数量 */
    private Integer quantity;

    /** 支付方式：POINTS/MOCK/OFFLINE */
    private String paymentMethod;

    /** 收货地址ID */
    private Long addressId;

    /** 收货人快照 */
    private String receiverName;

    /** 手机号快照 */
    private String receiverPhone;

    /** 地址快照 */
    private String receiverAddress;

    /** 快递公司 */
    private String shippingCompany;

    /** 快递单号 */
    private String trackingNo;

    /** 支付时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date payTime;

    /** 发货时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date shipTime;

    /** 完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date finishTime;

    /** 取消时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date cancelTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /** 备注 */
    private String remark;

    /** 订单状态中文（展示字段，不入库） */
    private String orderStatusText;

    /** 兑换时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public String getOrderNo()
    {
        return orderNo;
    }

    public void setOrderNo(String orderNo)
    {
        this.orderNo = orderNo;
    }

    public String getPayBatchNo()
    {
        return payBatchNo;
    }

    public void setPayBatchNo(String payBatchNo)
    {
        this.payBatchNo = payBatchNo;
    }

    public String getOrderType()
    {
        return orderType;
    }

    public void setOrderType(String orderType)
    {
        this.orderType = orderType;
    }

    public String getOrderStatus()
    {
        return orderStatus;
    }

    public void setOrderStatus(String orderStatus)
    {
        this.orderStatus = orderStatus;
    }

    public Long getSellerId()
    {
        return sellerId;
    }

    public void setSellerId(Long sellerId)
    {
        this.sellerId = sellerId;
    }

    public String getSellerName()
    {
        return sellerName;
    }

    public void setSellerName(String sellerName)
    {
        this.sellerName = sellerName;
    }

    public String getProductSource()
    {
        return productSource;
    }

    public void setProductSource(String productSource)
    {
        this.productSource = productSource;
    }

    public String getRedemptionCode()
    {
        return redemptionCode;
    }

    public void setRedemptionCode(String redemptionCode)
    {
        this.redemptionCode = redemptionCode;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public Long getProductId()
    {
        return productId;
    }

    public void setProductId(Long productId)
    {
        this.productId = productId;
    }

    public String getProductName()
    {
        return productName;
    }

    public void setProductName(String productName)
    {
        this.productName = productName;
    }

    public String getCoverUrl()
    {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl)
    {
        this.coverUrl = coverUrl;
    }

    public Integer getPointsCost()
    {
        return pointsCost;
    }

    public void setPointsCost(Integer pointsCost)
    {
        this.pointsCost = pointsCost;
    }

    public BigDecimal getPayAmount()
    {
        return payAmount;
    }

    public void setPayAmount(BigDecimal payAmount)
    {
        this.payAmount = payAmount;
    }

    public Integer getQuantity()
    {
        return quantity;
    }

    public void setQuantity(Integer quantity)
    {
        this.quantity = quantity;
    }

    public String getPaymentMethod()
    {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod)
    {
        this.paymentMethod = paymentMethod;
    }

    public Long getAddressId()
    {
        return addressId;
    }

    public void setAddressId(Long addressId)
    {
        this.addressId = addressId;
    }

    public String getReceiverName()
    {
        return receiverName;
    }

    public void setReceiverName(String receiverName)
    {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone()
    {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone)
    {
        this.receiverPhone = receiverPhone;
    }

    public String getReceiverAddress()
    {
        return receiverAddress;
    }

    public void setReceiverAddress(String receiverAddress)
    {
        this.receiverAddress = receiverAddress;
    }

    public String getShippingCompany()
    {
        return shippingCompany;
    }

    public void setShippingCompany(String shippingCompany)
    {
        this.shippingCompany = shippingCompany;
    }

    public String getTrackingNo()
    {
        return trackingNo;
    }

    public void setTrackingNo(String trackingNo)
    {
        this.trackingNo = trackingNo;
    }

    public Date getPayTime()
    {
        return payTime;
    }

    public void setPayTime(Date payTime)
    {
        this.payTime = payTime;
    }

    public Date getShipTime()
    {
        return shipTime;
    }

    public void setShipTime(Date shipTime)
    {
        this.shipTime = shipTime;
    }

    public Date getFinishTime()
    {
        return finishTime;
    }

    public void setFinishTime(Date finishTime)
    {
        this.finishTime = finishTime;
    }

    public Date getCancelTime()
    {
        return cancelTime;
    }

    public void setCancelTime(Date cancelTime)
    {
        this.cancelTime = cancelTime;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }

    public String getOrderStatusText()
    {
        return orderStatusText;
    }

    public void setOrderStatusText(String orderStatusText)
    {
        this.orderStatusText = orderStatusText;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }
}
