package com.ruoyi.shopping.mall.controller;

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
import com.ruoyi.shopping.domain.ShopCategory;
import com.ruoyi.shopping.domain.ShopProduct;
import com.ruoyi.shopping.service.IShopCategoryService;
import com.ruoyi.shopping.service.IShopProductService;

/**
 * 付费商城-商品（后台）。
 *
 * 复用 learning_shop_product 表，通过 sale_mode='CASH' 与积分商品区分；
 * 页面模板：templates/mall/product/。
 */
@Controller
@RequestMapping("/mall/product")
public class MallProductController extends BaseController
{
    private String prefix = "mall/product";

    @Autowired
    private IShopProductService shopProductService;

    @Autowired
    private IShopCategoryService shopCategoryService;

    @RequiresPermissions("mall:product:view")
    @GetMapping()
    public String product(ModelMap mmap)
    {
        mmap.put("categories", shopCategoryService.selectShopCategoryList(new ShopCategory()));
        return prefix + "/product";
    }

    @RequiresPermissions("mall:product:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        mmap.put("categories", shopCategoryService.selectShopCategoryList(new ShopCategory()));
        return prefix + "/add";
    }

    @RequiresPermissions("mall:product:edit")
    @GetMapping("/edit/{productId}")
    public String edit(@PathVariable("productId") Long productId, ModelMap mmap)
    {
        ShopProduct product = shopProductService.selectShopProductById(productId);
        if (product == null || !ShopProduct.SALE_MODE_CASH.equals(product.getSaleMode()))
        {
            return "redirect:/mall/product";
        }
        mmap.put("shopProduct", product);
        mmap.put("categories", shopCategoryService.selectShopCategoryList(new ShopCategory()));
        return prefix + "/edit";
    }

    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(ShopProduct product)
    {
        product.setSaleMode(ShopProduct.SALE_MODE_CASH);
        startPage();
        List<ShopProduct> list = shopProductService.selectShopProductList(product);
        return getDataTable(list);
    }

    @RequiresPermissions("mall:product:add")
    @Log(title = "付费商城商品", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@Validated ShopProduct product)
    {
        product.setSaleMode(ShopProduct.SALE_MODE_CASH);
        product.setCreateBy(getLoginName());
        return toAjax(shopProductService.insertShopProduct(product));
    }

    @RequiresPermissions("mall:product:edit")
    @Log(title = "付费商城商品", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@Validated ShopProduct product)
    {
        product.setSaleMode(ShopProduct.SALE_MODE_CASH);
        product.setUpdateBy(getLoginName());
        return toAjax(shopProductService.updateShopProduct(product));
    }

    @RequiresPermissions("mall:product:remove")
    @Log(title = "付费商城商品", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(shopProductService.deleteShopProductByIds(ids));
    }
}
