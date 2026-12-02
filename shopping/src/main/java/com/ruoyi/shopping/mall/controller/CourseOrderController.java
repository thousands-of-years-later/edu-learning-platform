package com.ruoyi.shopping.mall.controller;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.service.ICourseOrderService;

/** 课程商城订单（后台）。 */
@Controller
@RequestMapping("/mall/courseorder")
public class CourseOrderController extends BaseController
{
    private static final String PREFIX = "mall/courseorder";

    @Autowired
    private ICourseOrderService courseOrderService;

    @RequiresPermissions("mall:order:view")
    @GetMapping()
    public String order()
    {
        return PREFIX + "/order";
    }

    @RequiresPermissions("mall:order:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(ShopOrder order)
    {
        startPage();
        List<ShopOrder> list = courseOrderService.selectAdminList(order);
        return getDataTable(list);
    }

    @RequiresPermissions("mall:order:list")
    @GetMapping("/detail/{orderId}")
    public String detail(@PathVariable("orderId") Long orderId, ModelMap mmap)
    {
        mmap.put("order", courseOrderService.selectById(orderId));
        return PREFIX + "/detail";
    }

    @RequiresPermissions("mall:order:pay")
    @Log(title = "课程订单", businessType = BusinessType.UPDATE)
    @PostMapping("/pay")
    @ResponseBody
    public AjaxResult pay(Long orderId)
    {
        if (orderId == null)
        {
            return error("订单ID不能为空");
        }
        courseOrderService.adminPay(orderId, getLoginName());
        return success("已确认收款");
    }

    @RequiresPermissions("mall:order:cancel")
    @Log(title = "课程订单", businessType = BusinessType.UPDATE)
    @PostMapping("/cancel")
    @ResponseBody
    public AjaxResult cancel(Long orderId)
    {
        if (orderId == null)
        {
            return error("订单ID不能为空");
        }
        courseOrderService.cancelByAdmin(orderId);
        return success("订单已取消");
    }
}
