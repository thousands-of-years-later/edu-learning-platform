package com.ruoyi.web.controller.creator;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.shopping.domain.ShopOrder;
import com.ruoyi.shopping.service.ICourseOrderService;

/** 创作者中心-我的订单：只展示当前用户购买的课程订单。 */
@Controller
@RequestMapping("/creator/order")
public class CreatorOrderController extends BaseController
{
    @Autowired
    private ICourseOrderService courseOrderService;

    @RequiresPermissions("creator:order:view")
    @GetMapping()
    public String order()
    {
        return "creator/order/order";
    }

    @RequiresPermissions("creator:order:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list()
    {
        startPage();
        List<ShopOrder> list = courseOrderService.selectByUser(ShiroUtils.getUserId());
        return getDataTable(list);
    }
}
