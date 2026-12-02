package com.ruoyi.user.controller;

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
import com.ruoyi.user.domain.UserFlow;
import com.ruoyi.user.service.IUserWalletService;

/** 课程商城收益流水（后台）。 */
@Controller
@RequestMapping("/mall/flow")
public class UserFlowController extends BaseController
{
    @Autowired
    private IUserWalletService userWalletService;

    @RequiresPermissions("mall:flow:view")
    @GetMapping()
    public String flow()
    {
        return "mall/flow/flow";
    }

    @RequiresPermissions("mall:flow:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(UserFlow flow)
    {
        startPage();
        List<UserFlow> list = userWalletService.selectFlowList(flow);
        return getDataTable(list);
    }
}
