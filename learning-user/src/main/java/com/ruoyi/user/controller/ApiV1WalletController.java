package com.ruoyi.user.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.api.ApiContext;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.user.domain.UserAccount;
import com.ruoyi.user.service.IUserWalletService;

/** 用户收益账户/资金流水接口（Token 认证）。 */
@RestController
@RequestMapping("/api/v1/wallet")
public class ApiV1WalletController extends BaseController
{
    @Autowired
    private IUserWalletService userWalletService;

    @GetMapping("/account")
    public AjaxResult account()
    {
        UserAccount account = userWalletService.account(ApiContext.getUserId());
        AjaxResult ajax = AjaxResult.success();
        ajax.put("balance", account.getBalance());
        ajax.put("totalIncome", account.getTotalIncome());
        ajax.put("canSpend", false);
        return ajax;
    }

    @GetMapping("/flows")
    public TableDataInfo flows()
    {
        Long userId = ApiContext.getUserId();
        if (userId == null)
        {
            return getDataTable(java.util.List.of());
        }
        startPage();
        return getDataTable(userWalletService.flows(userId));
    }
}
