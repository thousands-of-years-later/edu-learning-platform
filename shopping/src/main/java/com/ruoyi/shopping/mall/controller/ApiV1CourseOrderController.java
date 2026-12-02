package com.ruoyi.shopping.mall.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.api.ApiContext;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.service.ICourseOrderService;

/** 课程商城订单接口（Token 认证）。 */
@RestController
@RequestMapping("/api/v1/mall/course/order")
public class ApiV1CourseOrderController extends BaseController
{
    @Autowired
    private ICourseOrderService courseOrderService;

    @Value("${mall.pay.mode:mock}")
    private String payMode;

    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult create(@RequestBody(required = false) Map<String, Object> body)
    {
        Long courseId = body == null ? null : Convert.toLong(body.get("courseId"));
        if (courseId == null)
        {
            return AjaxResult.error("课程ID不能为空");
        }
        ShopOrder order = courseOrderService.createOrder(ApiContext.getUserId(), courseId);
        AjaxResult ajax = AjaxResult.success("下单成功");
        ajax.put("orderId", order.getOrderId());
        ajax.put("orderNo", order.getOrderNo());
        ajax.put("courseId", order.getProductId());
        ajax.put("courseName", order.getProductName());
        ajax.put("payAmount", order.getPayAmount());
        ajax.put("orderStatus", "PENDING_PAYMENT");
        return ajax;
    }

    @GetMapping("/list")
    public TableDataInfo list()
    {
        Long userId = ApiContext.getUserId();
        if (userId == null)
        {
            return getDataTable(java.util.List.of());
        }
        startPage();
        return getDataTable(courseOrderService.selectByUser(userId));
    }

    @GetMapping("/detail")
    public AjaxResult detail(String orderId)
    {
        Long id = Convert.toLong(orderId);
        if (StringUtils.isNull(id))
        {
            return AjaxResult.error("订单ID不合法");
        }
        ShopOrder order = courseOrderService.selectByUserAndId(ApiContext.getUserId(), id);
        if (order == null)
        {
            return AjaxResult.error("订单不存在");
        }
        return AjaxResult.success(order);
    }

    @PostMapping(value = "/cancel", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult cancel(@RequestBody(required = false) Map<String, Object> body)
    {
        Long orderId = body == null ? null : Convert.toLong(body.get("orderId"));
        if (orderId == null)
        {
            return AjaxResult.error("订单ID不能为空");
        }
        courseOrderService.cancelByUser(ApiContext.getUserId(), orderId);
        return AjaxResult.success("订单已取消");
    }

    @PostMapping(value = "/mock-pay", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult mockPay(@RequestBody(required = false) Map<String, Object> body)
    {
        if (!"mock".equalsIgnoreCase(StringUtils.trim(payMode)))
        {
            return AjaxResult.error("当前环境未开启模拟支付");
        }
        Long orderId = body == null ? null : Convert.toLong(body.get("orderId"));
        if (orderId == null)
        {
            return AjaxResult.error("订单ID不能为空");
        }
        AjaxResult ajax = AjaxResult.success("支付成功");
        ajax.putAll(courseOrderService.mockPay(ApiContext.getUserId(), orderId));
        return ajax;
    }
}
