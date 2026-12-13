package com.ruoyi.shopping.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.course.domain.Course;
import com.ruoyi.course.service.ICourseService;
import com.ruoyi.shopping.domain.LearningCart;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.mapper.CourseCartMapper;
import com.ruoyi.shopping.mapper.ShopOrderMapper;
import com.ruoyi.shopping.service.ICourseCartService;
import com.ruoyi.shopping.service.ICourseOrderService;
import com.ruoyi.shopping.utils.MallOrderNoUtils;

/** 课程购物车与多课合并结算。 */
@Service
public class CourseCartServiceImpl implements ICourseCartService
{
    /** 单次合并结算上限 */
    private static final int MAX_CHECKOUT_COURSES = 50;

    /** 订单号撞号重试次数 */
    private static final int MAX_NO_ATTEMPTS = 3;

    @Autowired
    private CourseCartMapper courseCartMapper;

    @Autowired
    private ShopOrderMapper shopOrderMapper;

    @Autowired
    private ICourseService courseService;

    @Autowired
    private ICourseOrderService courseOrderService;

    @Override
    public Map<String, Object> list(Long userId)
    {
        checkLogin(userId);

        List<LearningCart> carts = courseCartMapper.selectCartItems(userId);
        List<Map<String, Object>> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        int validCount = 0;

        for (LearningCart cart : carts)
        {
            String invalidReason = invalidReason(cart, userId);
            boolean valid = invalidReason == null;
            BigDecimal price = cart.getPrice() == null ? BigDecimal.ZERO : cart.getPrice();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("courseId", cart.getCourseId());
            item.put("courseName", cart.getCourseName());
            item.put("coverUrl", cart.getCoverUrl());
            item.put("price", price.setScale(2, RoundingMode.HALF_UP));
            item.put("valid", valid);
            item.put("invalidReason", invalidReason);
            items.add(item);

            if (valid)
            {
                validCount++;
                totalAmount = totalAmount.add(price);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("count", items.size());
        result.put("validCount", validCount);
        result.put("totalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
        return result;
    }

    @Override
    public Map<String, Object> add(Long userId, Long courseId)
    {
        checkLogin(userId);
        if (courseId == null)
        {
            throw new ServiceException("课程ID不能为空");
        }

        Course course = courseService.selectCourseById(courseId);
        if (course == null)
        {
            throw new ServiceException("课程不存在或已下架");
        }
        if (!UserConstants.NORMAL.equals(course.getStatus()))
        {
            throw new ServiceException("课程「" + course.getCourseName() + "」不存在或已下架");
        }
        if (!Course.AUDIT_APPROVED.equals(course.getAuditStatus()))
        {
            throw new ServiceException("课程「" + course.getCourseName() + "」未通过审核");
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
            throw new ServiceException("您已拥有课程「" + course.getCourseName() + "」");
        }

        LearningCart cart = new LearningCart();
        cart.setUserId(userId);
        cart.setCourseId(courseId);

        boolean alreadyExists = false;
        try
        {
            courseCartMapper.insertCart(cart);
        }
        catch (DuplicateKeyException e)
        {
            alreadyExists = true;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("courseId", courseId);
        result.put("alreadyExists", alreadyExists);
        result.put("inCart", true);
        return result;
    }

    @Override
    public void remove(Long userId, Long courseId)
    {
        checkLogin(userId);
        if (courseId == null)
        {
            throw new ServiceException("课程ID不能为空");
        }
        courseCartMapper.deleteByUserAndCourse(userId, courseId);
    }

    @Override
    public void clear(Long userId)
    {
        checkLogin(userId);
        courseCartMapper.deleteByUser(userId);
    }

    @Override
    public Map<String, Object> confirm(Long userId, List<Long> courseIds)
    {
        checkLogin(userId);

        List<Long> ids = distinctCourseIds(courseIds);
        checkCheckoutSize(ids);
        Map<Long, Course> courses = validateCheckoutCourses(userId, ids);

        List<Map<String, Object>> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Long courseId : ids)
        {
            Course course = courses.get(courseId);
            BigDecimal price = course.getPrice().setScale(2, RoundingMode.HALF_UP);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("courseId", courseId);
            item.put("courseName", course.getCourseName());
            item.put("coverUrl", course.getCoverUrl());
            item.put("price", price);
            item.put("authorId", course.getAuthorId());
            item.put("authorName", course.getAuthorName());
            items.add(item);

            totalAmount = totalAmount.add(price);
        }
        totalAmount = totalAmount.setScale(2, RoundingMode.HALF_UP);

        List<ShopOrder> pending = shopOrderMapper.selectPendingCourseOrders(userId, ids);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderType", "COURSE");
        result.put("currency", "CNY");
        result.put("items", items);
        result.put("count", items.size());
        result.put("totalAmount", totalAmount);
        result.put("discountAmount", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        result.put("payAmount", totalAmount);
        result.put("hasPendingOrder", pending != null && !pending.isEmpty());
        result.put("pendingOrderCount", pending == null ? 0 : pending.size());
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> checkout(Long userId, List<Long> courseIds)
    {
        checkLogin(userId);

        List<Long> ids = distinctCourseIds(courseIds);
        checkCheckoutSize(ids);
        Map<Long, Course> courses = validateCheckoutCourses(userId, ids);

        // 按 courseId 升序锁课程行，串行化并发结算；锁后续查询能读到最新提交的订单
        List<Long> lockedIds = new ArrayList<>(ids);
        lockedIds.sort(Long::compareTo);
        for (Long lockedId : lockedIds)
        {
            shopOrderMapper.lockCourseRow(lockedId);
        }

        List<ShopOrder> pending = shopOrderMapper.selectPendingCourseOrdersForUpdate(userId, ids);
        if (pending != null && !pending.isEmpty())
        {
            throw new ServiceException("存在待支付订单，请先在订单列表支付或取消");
        }

        String payBatchNo = MallOrderNoUtils.generateBatchNo();
        List<Map<String, Object>> orderResults = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Long courseId : ids)
        {
            Course course = courses.get(courseId);
            ShopOrder order = buildCourseOrder(userId, course, payBatchNo);
            insertWithRetry(order);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("orderId", order.getOrderId());
            item.put("orderNo", order.getOrderNo());
            item.put("courseId", courseId);
            item.put("courseName", course.getCourseName());
            item.put("payAmount", order.getPayAmount());
            orderResults.add(item);

            totalAmount = totalAmount.add(order.getPayAmount());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("payBatchNo", payBatchNo);
        result.put("totalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
        result.put("orders", orderResults);
        return result;
    }

    @Override
    public Map<String, Object> mockPayBatch(Long userId, String payBatchNo)
    {
        checkLogin(userId);
        return courseOrderService.payBatch(userId, payBatchNo);
    }

    /** 购物车失效原因；有效返回 null */
    private String invalidReason(LearningCart cart, Long userId)
    {
        if (cart.getCourseName() == null || cart.getDelFlag() == null
                || !"0".equals(cart.getDelFlag()))
        {
            return "NOT_FOUND";
        }
        if (!UserConstants.NORMAL.equals(cart.getStatus()))
        {
            return "DELISTED";
        }
        if (!Course.AUDIT_APPROVED.equals(cart.getAuditStatus()))
        {
            return "NOT_APPROVED";
        }
        if (cart.getAuthorId() != null && cart.getAuthorId().equals(userId))
        {
            return "OWNED_BY_SELF";
        }
        if (cart.getEnrolled() != null && cart.getEnrolled() > 0)
        {
            return "ALREADY_ENROLLED";
        }
        return null;
    }

    private List<Long> distinctCourseIds(List<Long> courseIds)
    {
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        if (courseIds != null)
        {
            for (Long courseId : courseIds)
            {
                if (courseId != null)
                {
                    ids.add(courseId);
                }
            }
        }
        return new ArrayList<>(ids);
    }

    private void checkCheckoutSize(List<Long> ids)
    {
        if (ids.isEmpty())
        {
            throw new ServiceException("请选择课程");
        }
        if (ids.size() > MAX_CHECKOUT_COURSES)
        {
            throw new ServiceException("一次最多结算 " + MAX_CHECKOUT_COURSES + " 门课程");
        }
    }

    /** 结算前逐门校验课程可购买，返回 courseId -> Course */
    private Map<Long, Course> validateCheckoutCourses(Long userId, List<Long> ids)
    {
        Map<Long, Course> courses = new HashMap<>();
        for (Long courseId : ids)
        {
            Course course = courseService.selectCourseById(courseId);
            if (course == null)
            {
                throw new ServiceException("课程「" + courseId + "」不存在或已下架");
            }
            if (!UserConstants.NORMAL.equals(course.getStatus()))
            {
                throw new ServiceException("课程「" + course.getCourseName() + "」不存在或已下架");
            }
            if (!Course.AUDIT_APPROVED.equals(course.getAuditStatus()))
            {
                throw new ServiceException("课程「" + course.getCourseName() + "」未通过审核");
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
                throw new ServiceException("您已拥有课程「" + course.getCourseName() + "」");
            }
            courses.put(courseId, course);
        }
        return courses;
    }

    private ShopOrder buildCourseOrder(Long userId, Course course, String payBatchNo)
    {
        ShopOrder order = new ShopOrder();
        order.setUserId(userId);
        order.setPayBatchNo(payBatchNo);
        order.setProductId(course.getCourseId());
        order.setProductName(course.getCourseName());
        order.setCoverUrl(course.getCoverUrl());
        order.setSellerId(course.getAuthorId());
        order.setSellerName(course.getAuthorName());
        order.setPayAmount(course.getPrice().setScale(2, RoundingMode.HALF_UP));
        order.setQuantity(1);
        return order;
    }

    private void insertWithRetry(ShopOrder order)
    {
        for (int attempt = 0; attempt < MAX_NO_ATTEMPTS; attempt++)
        {
            order.setOrderNo(MallOrderNoUtils.generate());
            try
            {
                shopOrderMapper.insertCourseOrder(order);
                return;
            }
            catch (DuplicateKeyException e)
            {
                // 订单号撞车，重试
            }
        }
        throw new ServiceException("订单号生成失败，请重试");
    }

    private void checkLogin(Long userId)
    {
        if (userId == null)
        {
            throw new ServiceException("请先登录");
        }
    }
}
