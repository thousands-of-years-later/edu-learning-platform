package com.ruoyi.user.controller;

import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.user.domain.AdConfig;
import com.ruoyi.user.service.IAdConfigService;

/**
 * 后台广告配置。
 *
 * @author edu
 */
@Controller
@RequestMapping("/ad/config")
public class AdConfigController extends BaseController
{
    private String prefix = "ad/config";

    @Autowired
    private IAdConfigService adConfigService;

    @RequiresPermissions("ad:config:view")
    @GetMapping()
    public String config(ModelMap mmap)
    {
        mmap.put("draft", adConfigService.getDraft());
        mmap.put("published", adConfigService.getPublished());
        mmap.put("history", adConfigService.selectHistory());
        return prefix + "/config";
    }

    @RequiresPermissions("ad:config:edit")
    @Log(title = "广告配置", businessType = BusinessType.UPDATE)
    @PostMapping("/save")
    @ResponseBody
    public AjaxResult save(AdConfig config)
    {
        adConfigService.saveDraft(config, getLoginName());
        return success("草稿已保存");
    }

    @RequiresPermissions("ad:config:publish")
    @Log(title = "广告配置", businessType = BusinessType.UPDATE)
    @PostMapping("/publish")
    @ResponseBody
    public AjaxResult publish()
    {
        adConfigService.publish(getLoginName());
        return success("已发布，客户端下次拉取生效");
    }

    @RequiresPermissions("ad:config:publish")
    @Log(title = "广告配置", businessType = BusinessType.UPDATE)
    @PostMapping("/rollback")
    @ResponseBody
    public AjaxResult rollback(Long configId)
    {
        adConfigService.rollback(configId, getLoginName());
        return success("已按历史版本生成新版本并发布");
    }
}
