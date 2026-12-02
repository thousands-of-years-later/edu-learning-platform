package com.ruoyi.shopping.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.shopping.domain.ShopAddress;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.domain.ShopProduct;
import com.ruoyi.shopping.mapper.ShopOrderMapper;
import com.ruoyi.shopping.mapper.ShopProductMapper;
import com.ruoyi.shopping.service.IMallOrderService;
import com.ruoyi.shopping.service.IShopAddressService;
import com.ruoyi.shopping.utils.MallOrderNoUtils;

/**
 * 付费商城订单服务。
 *
 * 关键设计：
 * - 创建订单不扣库存，确认收款时才按数量扣库存，避免未付款订单锁库存；
 * - 状态流转全部用条件 UPDATE，重复支付/取消不会产生二次扣减；
 * - 地址在下单时保存快照，用户之后修改地址不影响历史订单。
 */
@Service
public class MallOrderServiceImpl implements IMallOrderService
{
    private static final int MAX_CODE_ATTEMPTS = 3;

    @Autowired
    private ShopOrderMapper shopOrderMapper;

    @Autowired
    private ShopProductMapper shopProductMapper;

    @Autowired
    private IShopAddressService shopAddressService;

    @Override
    public List<ShopOrder> selectMallOrderList(ShopOrder order)
    {
        ShopOrder query = order == null ? new ShopOrder() : order;
        query.setOrderNo(StringUtils.trim(query.getOrderNo()));
        query.setUserName(StringUtils.trim(query.getUserName()));
        query.setProductName(StringUtils.trim(query.getProductName()));
        return shopOrderMapper.selectMallOrderList(query);
    }

    @Override
    public ShopOrder selectMallOrderById(Long orderId)
    {
        return orderId == null ? null : shopOrderMapper.selectMallOrderById(orderId);
    }

    @Override
    public List<ShopOrder> selectMallOrdersByUser(Long userId, String status)
    {
        return userId == null ? List.of() : shopOrderMapper.selectMallOrdersByUser(userId, status);
    }

    @Override
    public ShopOrder selectMallOrderByUserAndId(Long userId, Long orderId)
    {
        return userId == null || orderId == null ? null : shopOrderMapper.selectMallOrderByUserAndId(userId, orderId);
    }

    @Override
    @Transactional
    public Map<String, Object> createOrder(Long userId, Long productId, Integer quantity, Long addressId)
    {
        if (userId == null)
        {
            throw new ServiceException("请先登录");
        }
        if (productId == null)
        {
            throw new ServiceException("商品ID不能为空");
        }
        int count = quantity == null ? 1 : quantity;
        if (count < 1 || count > 99)
        {
            throw new ServiceException("购买数量必须在 1~99 之间");
        }

        ShopProduct product = shopProductMapper.selectVisibleProductById(productId);
        if (product == null || !ShopProduct.SALE_MODE_CASH.equals(product.getSaleMode()))
        {
            throw new ServiceException("商品不存在或已下架");
        }
        if (product.getCashPrice() == null || product.getCashPrice().compareTo(BigDecimal.ZERO) <= 0)
        {
            throw new ServiceException("商品价格异常，请稍后再试");
        }
        if (product.getStock() == null || product.getStock() < count)
        {
            throw new ServiceException("商品库存不足");
        }

        ShopAddress address = shopAddressService.selectByIdAndUser(userId, addressId);
        if (address == null)
        {
            throw new ServiceException("收货地址不存在，请重新选择");
        }

        BigDecimal amount = product.getCashPrice().multiply(BigDecimal.valueOf(count))
                .setScale(2, RoundingMode.HALF_UP);

        ShopOrder order = new ShopOrder();
        order.setUserId(userId);
        order.setProductId(productId);
        order.setProductName(product.getProductName());
        order.setCoverUrl(product.getCoverUrl());
        order.setPayAmount(amount);
        order.setQuantity(count);
        order.setAddressId(address.getAddressId());
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getReceiverPhone());
        order.setReceiverAddress(address.getDetailAddress());
        order.setRemark("付费商城下单");

        insertWithUniqueNo(order);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getOrderId());
        result.put("orderNo", order.getOrderNo());
        result.put("productId", productId);
        result.put("productName", product.getProductName());
        result.put("quantity", count);
        result.put("payAmount", amount);
        result.put("orderStatus", ShopOrder.STATUS_PENDING_PAYMENT);
        return result;
    }

    private void insertWithUniqueNo(ShopOrder order)
    {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++)
        {
            order.setOrderNo(MallOrderNoUtils.generate());
            try
            {
                shopOrderMapper.insertCashOrder(order);
                return;
            }
            catch (DuplicateKeyException e)
            {
                // 订单号撞车，换一个重试
            }
        }
        throw new ServiceException("订单号生成失败，请重试");
    }

    @Override
    @Transactional
    public Map<String, Object> mockPay(Long userId, Long orderId)
    {
        ShopOrder order = selectMallOrderByUserAndId(userId, orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        return payOrder(order, "MOCK");
    }

    @Override
    @Transactional
    public Map<String, Object> adminPay(Long orderId, String operator)
    {
        ShopOrder order = selectMallOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        return payOrder(order, "OFFLINE");
    }

    /**
     * 确认收款：状态条件更新 → 扣库存，两个动作在同一事务。
     * 已支付订单直接返回成功，保证重复点击/重复请求幂等。
     */
    private Map<String, Object> payOrder(ShopOrder order, String paymentMethod)
    {
        if (ShopOrder.STATUS_CANCELLED.equals(order.getOrderStatus()))
        {
            throw new ServiceException("订单已取消，不能付款");
        }
        if (ShopOrder.STATUS_PAID.equals(order.getOrderStatus())
                || ShopOrder.STATUS_SHIPPED.equals(order.getOrderStatus())
                || ShopOrder.STATUS_COMPLETED.equals(order.getOrderStatus()))
        {
            return payResult(order, true);
        }
        if (!ShopOrder.STATUS_PENDING_PAYMENT.equals(order.getOrderStatus()))
        {
            throw new ServiceException("当前订单状态不能付款");
        }

        if (shopOrderMapper.markPaid(order.getOrderId(), paymentMethod) == 0)
        {
            // 并发下可能已被另一个请求支付成功
            ShopOrder latest = shopOrderMapper.selectMallOrderById(order.getOrderId());
            if (latest != null && (ShopOrder.STATUS_PAID.equals(latest.getOrderStatus())
                    || ShopOrder.STATUS_SHIPPED.equals(latest.getOrderStatus())
                    || ShopOrder.STATUS_COMPLETED.equals(latest.getOrderStatus())))
            {
                return payResult(latest, true);
            }
            throw new ServiceException("订单状态已变化，请刷新后重试");
        }

        if (shopProductMapper.decreaseCashStock(order.getProductId(), order.getQuantity()) == 0)
        {
            // 抛异常回滚上面的状态更新
            throw new ServiceException("商品库存不足或已下架，请联系管理员");
        }

        ShopOrder latest = shopOrderMapper.selectMallOrderById(order.getOrderId());
        return payResult(latest == null ? order : latest, false);
    }

    private Map<String, Object> payResult(ShopOrder order, boolean alreadyPaid)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getOrderId());
        result.put("orderNo", order.getOrderNo());
        result.put("orderStatus", order.getOrderStatus());
        result.put("paymentMethod", order.getPaymentMethod());
        result.put("alreadyPaid", alreadyPaid);
        return result;
    }

    @Override
    @Transactional
    public void ship(Long orderId, String shippingCompany, String trackingNo)
    {
        if (orderId == null)
        {
            throw new ServiceException("订单ID不能为空");
        }
        String company = StringUtils.trim(shippingCompany);
        String tracking = StringUtils.trim(trackingNo);
        if (StringUtils.isEmpty(company) || StringUtils.isEmpty(tracking))
        {
            throw new ServiceException("快递公司和快递单号不能为空");
        }
        if (shopOrderMapper.shipOrder(orderId, company, tracking) == 0)
        {
            throw new ServiceException("只有已付款订单可以发货");
        }
    }

    @Override
    @Transactional
    public void complete(Long orderId)
    {
        if (shopOrderMapper.completeOrder(orderId) == 0)
        {
            throw new ServiceException("只有已发货订单可以完成");
        }
    }

    @Override
    @Transactional
    public void cancelByUser(Long userId, Long orderId)
    {
        ShopOrder order = selectMallOrderByUserAndId(userId, orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        cancel(order);
    }

    @Override
    @Transactional
    public void cancelByAdmin(Long orderId)
    {
        ShopOrder order = selectMallOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        cancel(order);
    }

    private void cancel(ShopOrder order)
    {
        if (ShopOrder.STATUS_CANCELLED.equals(order.getOrderStatus()))
        {
            return;
        }
        if (!ShopOrder.STATUS_PENDING_PAYMENT.equals(order.getOrderStatus()))
        {
            throw new ServiceException("只有待付款订单可以取消");
        }
        if (shopOrderMapper.cancelOrder(order.getOrderId()) == 0)
        {
            throw new ServiceException("订单状态已变化，请刷新后重试");
        }
    }
}
