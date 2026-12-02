package com.ruoyi.shopping.mall.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.shopping.domain.ShopCategory;
import com.ruoyi.shopping.service.IShopCategoryService;

/**
 * 付费商城-商品分类（Token 认证）。
 *
 * 分类表和积分商城共用；付费商城只暴露启用中的分类。
 */
@RestController
@RequestMapping("/api/v1/mall/category")
public class ApiV1MallCategoryController extends BaseController
{
    @Autowired
    private IShopCategoryService shopCategoryService;

    @GetMapping("/list")
    public TableDataInfo list()
    {
        ShopCategory query = new ShopCategory();
        query.setStatus(ShopCategory.STATUS_NORMAL);
        return getDataTable(shopCategoryService.selectShopCategoryList(query));
    }
}
