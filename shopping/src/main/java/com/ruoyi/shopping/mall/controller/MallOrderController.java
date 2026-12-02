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
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.service.IMallOrderService;

/**
 * 付费商城-订单（后台）。
 *
 * 只管理 order_type='CASH' 的订单；积分兑换记录仍在 /shop/order。
 */
@Controller
@RequestMapping("/mall/order")
public class MallOrderController extends BaseController
{
    private String prefix = "mall/order";

    @Autowired
    private IMallOrderService mallOrderService;

    @RequiresPermissions("mall:order:view")
    @GetMapping()
    public String order()
    {
        return prefix + "/order";
    }

    @RequiresPermissions("mall:order:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(ShopOrder order)
    {
        startPage();
        List<ShopOrder> list = mallOrderService.selectMallOrderList(order);
        return getDataTable(list);
    }

    @RequiresPermissions("mall:order:list")
    @GetMapping("/detail/{orderId}")
    public String detail(@PathVariable("orderId") Long orderId, ModelMap mmap)
    {
        mmap.put("order", mallOrderService.selectMallOrderById(orderId));
        return prefix + "/detail";
    }

    @RequiresPermissions("mall:order:ship")
    @GetMapping("/ship/{orderId}")
    public String shipView(@PathVariable("orderId") Long orderId, ModelMap mmap)
    {
        mmap.put("order", mallOrderService.selectMallOrderById(orderId));
        return prefix + "/ship";
    }

    @RequiresPermissions("mall:order:pay")
    @Log(title = "付费商城订单", businessType = BusinessType.UPDATE)
    @PostMapping("/pay")
    @ResponseBody
    public AjaxResult pay(Long orderId)
    {
        if (orderId == null)
        {
            return error("订单ID不能为空");
        }
        mallOrderService.adminPay(orderId, getLoginName());
        return success("已确认收款");
    }

    @RequiresPermissions("mall:order:ship")
    @Log(title = "付费商城订单", businessType = BusinessType.UPDATE)
    @PostMapping("/ship")
    @ResponseBody
    public AjaxResult ship(Long orderId, String shippingCompany, String trackingNo)
    {
        if (orderId == null)
        {
            return error("订单ID不能为空");
        }
        if (StringUtils.isEmpty(shippingCompany) || StringUtils.isEmpty(trackingNo))
        {
            return error("快递公司和快递单号不能为空");
        }
        mallOrderService.ship(orderId, shippingCompany, trackingNo);
        return success("已发货");
    }

    @RequiresPermissions("mall:order:complete")
    @Log(title = "付费商城订单", businessType = BusinessType.UPDATE)
    @PostMapping("/complete")
    @ResponseBody
    public AjaxResult complete(Long orderId)
    {
        mallOrderService.complete(orderId);
        return success("订单已完成");
    }

    @RequiresPermissions("mall:order:cancel")
    @Log(title = "付费商城订单", businessType = BusinessType.UPDATE)
    @PostMapping("/cancel")
    @ResponseBody
    public AjaxResult cancel(Long orderId)
    {
        mallOrderService.cancelByAdmin(orderId);
        return success("订单已取消");
    }
}
