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
import com.ruoyi.shopping.service.IMallOrderService;

/**
 * 付费商城-订单接口（Token 认证）。
 *
 * POST /api/v1/mall/order/create
 * GET  /api/v1/mall/order/list
 * GET  /api/v1/mall/order/detail
 * POST /api/v1/mall/order/cancel
 * POST /api/v1/mall/order/mock-pay   （仅 mall.pay.mode=mock）
 */
@RestController
@RequestMapping("/api/v1/mall/order")
public class ApiV1MallOrderController extends BaseController
{
    @Autowired
    private IMallOrderService mallOrderService;

    @Value("${mall.pay.mode:mock}")
    private String payMode;

    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult create(@RequestBody(required = false) Map<String, Object> body)
    {
        if (body == null)
        {
            return AjaxResult.error("请求参数不能为空");
        }
        Long productId = Convert.toLong(body.get("productId"));
        Integer quantity = Convert.toInt(body.get("quantity"), 1);
        Long addressId = Convert.toLong(body.get("addressId"));
        AjaxResult ajax = AjaxResult.success("下单成功");
        ajax.putAll(mallOrderService.createOrder(ApiContext.getUserId(), productId, quantity, addressId));
        return ajax;
    }

    @GetMapping("/list")
    public TableDataInfo list(String status)
    {
        Long userId = ApiContext.getUserId();
        if (userId == null)
        {
            return getDataTable(java.util.List.of());
        }
        startPage();
        return getDataTable(mallOrderService.selectMallOrdersByUser(userId, StringUtils.trim(status)));
    }

    @GetMapping("/detail")
    public AjaxResult detail(String orderId)
    {
        Long id = Convert.toLong(orderId);
        if (StringUtils.isNull(id))
        {
            return AjaxResult.error("订单ID不合法");
        }
        ShopOrder order = mallOrderService.selectMallOrderByUserAndId(ApiContext.getUserId(), id);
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
        mallOrderService.cancelByUser(ApiContext.getUserId(), orderId);
        return AjaxResult.success("订单已取消");
    }

    /**
     * 模拟支付：仅开发环境可用，生产环境把 mall.pay.mode 改成 offline 后此接口直接拒绝。
     */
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
        ajax.putAll(mallOrderService.mockPay(ApiContext.getUserId(), orderId));
        return ajax;
    }
}
