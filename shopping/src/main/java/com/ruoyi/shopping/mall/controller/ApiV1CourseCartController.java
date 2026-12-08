package com.ruoyi.shopping.mall.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.shopping.domain.CourseCartCheckoutRequest;
import com.ruoyi.shopping.service.ICourseCartService;

/** 课程购物车与多课合并结算接口（Token 认证）。 */
@RestController
@RequestMapping("/api/v1/mall/course/cart")
public class ApiV1CourseCartController extends BaseController
{
    @Autowired
    private ICourseCartService courseCartService;

    @Value("${mall.pay.mode:mock}")
    private String payMode;

    @GetMapping("/list")
    public AjaxResult list()
    {
        return AjaxResult.success(courseCartService.list(ApiContext.getUserId()));
    }

    @PostMapping(value = "/add", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult add(@RequestBody(required = false) Map<String, Object> body)
    {
        Long courseId = body == null ? null : Convert.toLong(body.get("courseId"));
        if (courseId == null)
        {
            return AjaxResult.error("课程ID不能为空");
        }
        return AjaxResult.success("已加入购物车",
                courseCartService.add(ApiContext.getUserId(), courseId));
    }

    @PostMapping(value = "/remove", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult remove(@RequestBody(required = false) Map<String, Object> body)
    {
        Long courseId = body == null ? null : Convert.toLong(body.get("courseId"));
        if (courseId == null)
        {
            return AjaxResult.error("课程ID不能为空");
        }
        courseCartService.remove(ApiContext.getUserId(), courseId);
        return AjaxResult.success("已移出购物车");
    }

    @PostMapping("/clear")
    public AjaxResult clear()
    {
        courseCartService.clear(ApiContext.getUserId());
        return AjaxResult.success("购物车已清空");
    }

    @PostMapping(value = "/confirm", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult confirm(@RequestBody(required = false) CourseCartCheckoutRequest body)
    {
        Map<String, Object> result = courseCartService.confirm(ApiContext.getUserId(),
                body == null ? null : body.getCourseIds());

        boolean mock = "mock".equalsIgnoreCase(StringUtils.trim(payMode));
        List<Map<String, Object>> paymentMethods = new ArrayList<>();
        Map<String, Object> method = new LinkedHashMap<>();
        if (mock)
        {
            method.put("code", "MOCK");
            method.put("name", "模拟支付");
            method.put("enabled", true);
            method.put("description", "演示环境，提交后直接支付成功");
        }
        else
        {
            method.put("code", "OFFLINE");
            method.put("name", "线下确认");
            method.put("enabled", true);
            method.put("description", "提交订单后由管理员确认收款");
        }
        paymentMethods.add(method);

        result.put("payMode", mock ? "mock" : "offline");
        result.put("mockPayEnabled", mock);
        result.put("paymentMethods", paymentMethods);
        return AjaxResult.success("确认订单", result);
    }

    @PostMapping(value = "/checkout", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult checkout(@RequestBody(required = false) CourseCartCheckoutRequest body)
    {
        return AjaxResult.success("结算成功",
                courseCartService.checkout(ApiContext.getUserId(),
                        body == null ? null : body.getCourseIds()));
    }

    @PostMapping(value = "/mock-pay", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult mockPay(@RequestBody(required = false) Map<String, Object> body)
    {
        if (!"mock".equalsIgnoreCase(StringUtils.trim(payMode)))
        {
            return AjaxResult.error("当前环境未开启模拟支付");
        }
        String payBatchNo = body == null ? null : (String) body.get("payBatchNo");
        if (StringUtils.isEmpty(StringUtils.trim(payBatchNo)))
        {
            return AjaxResult.error("批次号不能为空");
        }
        return AjaxResult.success("支付成功",
                courseCartService.mockPayBatch(ApiContext.getUserId(), payBatchNo));
    }
}
