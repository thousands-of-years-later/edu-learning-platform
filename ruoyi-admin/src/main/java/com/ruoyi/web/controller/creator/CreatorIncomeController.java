package com.ruoyi.web.controller.creator;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.user.domain.UserFlow;
import com.ruoyi.user.service.IUserWalletService;

/** 创作者中心-我的收益：余额 + 当前用户流水。 */
@Controller
@RequestMapping("/creator/income")
public class CreatorIncomeController extends BaseController
{
    @Autowired
    private IUserWalletService userWalletService;

    @RequiresPermissions("creator:income:view")
    @GetMapping()
    public String income(ModelMap mmap)
    {
        mmap.put("account", userWalletService.account(ShiroUtils.getUserId()));
        return "creator/income/income";
    }

    @RequiresPermissions("creator:income:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list()
    {
        startPage();
        List<UserFlow> list = userWalletService.flows(ShiroUtils.getUserId());
        return getDataTable(list);
    }
}
