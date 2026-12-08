package com.ruoyi.user.controller;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.annotation.Validated;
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
import com.ruoyi.user.domain.AdSlot;
import com.ruoyi.user.service.IAdSlotService;

/**
 * 后台广告位管理。
 *
 * @author edu
 */
@Controller
@RequestMapping("/ad/slot")
public class AdSlotController extends BaseController
{
    private String prefix = "ad/slot";

    @Autowired
    private IAdSlotService adSlotService;

    @RequiresPermissions("ad:slot:view")
    @GetMapping()
    public String slot()
    {
        return prefix + "/slot";
    }

    @RequiresPermissions("ad:slot:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("ad:slot:edit")
    @GetMapping("/edit/{slotId}")
    public String edit(@PathVariable("slotId") Long slotId, ModelMap mmap)
    {
        mmap.put("adSlot", adSlotService.selectAdSlotById(slotId));
        return prefix + "/edit";
    }

    @RequiresPermissions("ad:slot:view")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(AdSlot slot)
    {
        startPage();
        List<AdSlot> list = adSlotService.selectAdSlotList(slot);
        return getDataTable(list);
    }

    @RequiresPermissions("ad:slot:add")
    @Log(title = "广告位", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@Validated AdSlot slot)
    {
        slot.setCreateBy(getLoginName());
        return toAjax(adSlotService.insertAdSlot(slot));
    }

    @RequiresPermissions("ad:slot:edit")
    @Log(title = "广告位", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@Validated AdSlot slot)
    {
        slot.setUpdateBy(getLoginName());
        return toAjax(adSlotService.updateAdSlot(slot));
    }

    @RequiresPermissions("ad:slot:remove")
    @Log(title = "广告位", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(adSlotService.deleteAdSlotByIds(ids, getLoginName()));
    }

    @PostMapping("/checkSlotCodeUnique")
    @ResponseBody
    public boolean checkSlotCodeUnique(AdSlot slot)
    {
        return adSlotService.checkSlotCodeUnique(slot);
    }
}
