package com.ruoyi.shopping.service.impl;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.course.domain.Course;
import com.ruoyi.course.domain.CourseEnrollment;
import com.ruoyi.course.mapper.CourseEnrollmentMapper;
import com.ruoyi.course.service.ICourseService;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.mapper.ShopOrderMapper;
import com.ruoyi.shopping.service.ICourseOrderService;
import com.ruoyi.shopping.utils.MallOrderNoUtils;
import com.ruoyi.user.service.IUserWalletService;

@Service
public class CourseOrderServiceImpl implements ICourseOrderService
{
    private static final int MAX_NO_ATTEMPTS = 3;

    @Autowired
    private ShopOrderMapper shopOrderMapper;

    @Autowired
    private ICourseService courseService;

    @Autowired
    private CourseEnrollmentMapper courseEnrollmentMapper;

    @Autowired
    private IUserWalletService userWalletService;

    @Override
    @Transactional
    public ShopOrder createOrder(Long userId, Long courseId)
    {
        if (userId == null)
        {
            throw new ServiceException("请先登录");
        }
        Course course = courseService.selectCourseById(courseId);
        if (course == null || !"0".equals(course.getStatus())
                || !Course.AUDIT_APPROVED.equals(course.getAuditStatus()))
        {
            throw new ServiceException("课程不存在或未上架");
        }
        if (course.getAuthorId() != null && course.getAuthorId().equals(userId))
        {
            throw new ServiceException("不能购买自己创建的课程");
        }
        if (course.getPrice() == null || course.getPrice().signum() <= 0)
        {
            throw new ServiceException("免费课程请直接加入");
        }
        if (courseService.isEnrolled(userId, courseId))
        {
            throw new ServiceException("您已拥有该课程");
        }

        ShopOrder order = new ShopOrder();
        order.setUserId(userId);
        order.setProductId(courseId);
        order.setProductName(course.getCourseName());
        order.setCoverUrl(course.getCoverUrl());
        order.setSellerId(course.getAuthorId());
        order.setSellerName(course.getAuthorName());
        order.setPayAmount(course.getPrice());
        order.setQuantity(1);

        for (int attempt = 0; attempt < MAX_NO_ATTEMPTS; attempt++)
        {
            order.setOrderNo(MallOrderNoUtils.generate());
            try
            {
                shopOrderMapper.insertCourseOrder(order);
                return order;
            }
            catch (DuplicateKeyException e)
            {
                // 订单号撞车，重试
            }
        }
        throw new ServiceException("订单号生成失败，请重试");
    }

    @Override
    @Transactional
    public Map<String, Object> mockPay(Long userId, Long orderId)
    {
        ShopOrder order = shopOrderMapper.selectCourseOrderByUserAndId(userId, orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        return pay(order, "MOCK");
    }

    @Override
    @Transactional
    public Map<String, Object> adminPay(Long orderId, String operator)
    {
        ShopOrder order = shopOrderMapper.selectCourseOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        return pay(order, "OFFLINE");
    }

    private Map<String, Object> pay(ShopOrder order, String paymentMethod)
    {
        if (ShopOrder.STATUS_CANCELLED.equals(order.getOrderStatus()))
        {
            throw new ServiceException("订单已取消");
        }
        if (ShopOrder.STATUS_PAID.equals(order.getOrderStatus()))
        {
            return payResult(order, true);
        }
        if (!ShopOrder.STATUS_PENDING_PAYMENT.equals(order.getOrderStatus()))
        {
            throw new ServiceException("当前订单状态不能支付");
        }

        if (shopOrderMapper.markCoursePaid(order.getOrderId(), paymentMethod) == 0)
        {
            ShopOrder latest = shopOrderMapper.selectCourseOrderById(order.getOrderId());
            if (latest != null && ShopOrder.STATUS_PAID.equals(latest.getOrderStatus()))
            {
                return payResult(latest, true);
            }
            throw new ServiceException("订单状态已变化，请刷新");
        }

        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setUserId(order.getUserId());
        enrollment.setCourseId(order.getProductId());
        enrollment.setOrderId(order.getOrderId());
        enrollment.setSource(CourseEnrollment.SOURCE_PURCHASE);
        courseEnrollmentMapper.insertEnrollment(enrollment);

        BigDecimal amount = order.getPayAmount() == null ? BigDecimal.ZERO : order.getPayAmount();
        userWalletService.recordCoursePayment(order.getUserId(), order.getSellerId(),
                order.getOrderId(), order.getProductId(), order.getProductName(),
                amount, paymentMethod);

        ShopOrder latest = shopOrderMapper.selectCourseOrderById(order.getOrderId());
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
    public void cancelByUser(Long userId, Long orderId)
    {
        ShopOrder order = shopOrderMapper.selectCourseOrderByUserAndId(userId, orderId);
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
        ShopOrder order = shopOrderMapper.selectCourseOrderById(orderId);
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
        if (shopOrderMapper.cancelCourseOrder(order.getOrderId()) == 0)
        {
            throw new ServiceException("订单状态已变化，请刷新");
        }
    }

    @Override
    public List<ShopOrder> selectByUser(Long userId)
    {
        return shopOrderMapper.selectCourseOrdersByUser(userId);
    }

    @Override
    public ShopOrder selectByUserAndId(Long userId, Long orderId)
    {
        return shopOrderMapper.selectCourseOrderByUserAndId(userId, orderId);
    }

    @Override
    public List<ShopOrder> selectAdminList(ShopOrder query)
    {
        ShopOrder q = query == null ? new ShopOrder() : query;
        q.setOrderNo(StringUtils.trim(q.getOrderNo()));
        q.setUserName(StringUtils.trim(q.getUserName()));
        q.setProductName(StringUtils.trim(q.getProductName()));
        return shopOrderMapper.selectCourseOrderList(q);
    }

    @Override
    public ShopOrder selectById(Long orderId)
    {
        return shopOrderMapper.selectCourseOrderById(orderId);
    }
}
