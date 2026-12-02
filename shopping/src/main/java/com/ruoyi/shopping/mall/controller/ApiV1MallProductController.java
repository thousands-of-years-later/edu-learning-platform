package com.ruoyi.shopping.mall.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.shopping.domain.ShopProduct;
import com.ruoyi.shopping.service.IShopProductService;

/**
 * 付费商城-商品接口（Token 认证）。
 *
 * GET /api/v1/mall/product/list
 * GET /api/v1/mall/product/detail
 */
@RestController
@RequestMapping("/api/v1/mall/product")
public class ApiV1MallProductController extends BaseController
{
    @Autowired
    private IShopProductService shopProductService;

    @GetMapping("/list")
    public TableDataInfo list(ShopProduct product)
    {
        product.setSaleMode(ShopProduct.SALE_MODE_CASH);
        startPage();
        return getDataTable(shopProductService.selectVisibleProductList(product));
    }

    @GetMapping("/detail")
    public AjaxResult detail(String productId)
    {
        Long id = Convert.toLong(productId);
        if (StringUtils.isNull(id))
        {
            return AjaxResult.error("商品ID不合法");
        }
        ShopProduct product = shopProductService.selectVisibleProductById(id);
        if (StringUtils.isNull(product) || !ShopProduct.SALE_MODE_CASH.equals(product.getSaleMode()))
        {
            return AjaxResult.error("商品不存在或已下架");
        }
        return AjaxResult.success(product);
    }
}
