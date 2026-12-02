package com.ruoyi.shopping.service.impl;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.shopping.domain.ShopCategory;
import com.ruoyi.shopping.domain.ShopProduct;
import com.ruoyi.shopping.mapper.ShopCategoryMapper;
import com.ruoyi.shopping.mapper.ShopProductMapper;
import com.ruoyi.shopping.service.IShopProductService;

/**
 * 积分商城-商品 服务层处理
 *
 * @author edu
 */
@Service
public class ShopProductServiceImpl implements IShopProductService
{
    @Autowired
    private ShopProductMapper shopProductMapper;

    @Autowired
    private ShopCategoryMapper shopCategoryMapper;

    @Override
    public List<ShopProduct> selectShopProductList(ShopProduct product)
    {
        ShopProduct query = product == null ? new ShopProduct() : product;
        query.setProductName(StringUtils.trim(query.getProductName()));
        // 兼容旧后台：未指定售卖方式时只看积分商品
        if (StringUtils.isEmpty(query.getSaleMode()))
        {
            query.setSaleMode(ShopProduct.SALE_MODE_POINTS);
        }
        return shopProductMapper.selectShopProductList(query);
    }

    @Override
    public ShopProduct selectShopProductById(Long productId)
    {
        return productId == null ? null : shopProductMapper.selectShopProductById(productId);
    }

    @Override
    public List<ShopProduct> selectVisibleProductList(ShopProduct product)
    {
        ShopProduct query = product == null ? new ShopProduct() : product;
        query.setKeyword(StringUtils.trim(query.getKeyword()));
        if (StringUtils.isEmpty(query.getSaleMode()))
        {
            query.setSaleMode(ShopProduct.SALE_MODE_POINTS);
        }
        return shopProductMapper.selectVisibleProductList(query);
    }

    @Override
    public ShopProduct selectVisibleProductById(Long productId)
    {
        return productId == null ? null : shopProductMapper.selectVisibleProductById(productId);
    }

    @Override
    public int insertShopProduct(ShopProduct product)
    {
        validate(product, true);
        return shopProductMapper.insertShopProduct(product);
    }

    @Override
    public int updateShopProduct(ShopProduct product)
    {
        if (product.getProductId() == null)
        {
            throw new ServiceException("商品ID不能为空");
        }
        validate(product, false);
        return shopProductMapper.updateShopProduct(product);
    }

    @Override
    public int deleteShopProductByIds(String ids)
    {
        Long[] productIds = Convert.toLongArray(ids);
        if (productIds == null || productIds.length == 0)
        {
            throw new ServiceException("未选择要删除的商品");
        }
        return shopProductMapper.deleteShopProductByIds(productIds);
    }

    /**
     * 后台新增/修改校验。
     *
     * 分类只要求「存在且未删除」，停用分类下的商品仍可编辑（否则分类停用后连改价/下架都做不了），
     * 但用户端可见性会通过分类状态过滤掉。
     */
    private void validate(ShopProduct product, boolean insert)
    {
        product.setProductName(StringUtils.trim(product.getProductName()));
        if (StringUtils.isEmpty(product.getProductName()))
        {
            throw new ServiceException("商品名称不能为空");
        }
        if (StringUtils.isEmpty(product.getSaleMode()))
        {
            product.setSaleMode(ShopProduct.SALE_MODE_POINTS);
        }
        if (ShopProduct.SALE_MODE_CASH.equals(product.getSaleMode()))
        {
            BigDecimal price = product.getCashPrice();
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0)
            {
                throw new ServiceException("现金售价必须大于 0");
            }
            if (price.scale() > 2)
            {
                price = price.setScale(2, java.math.RoundingMode.HALF_UP);
                product.setCashPrice(price);
            }
            // 现金商品不消耗积分，避免出现 0 积分商品被积分兑换
            product.setPointsPrice(0);
        }
        else if (!ShopProduct.SALE_MODE_POINTS.equals(product.getSaleMode()))
        {
            throw new ServiceException("售卖方式不合法");
        }
        else if (product.getPointsPrice() == null || product.getPointsPrice() < 1)
        {
            throw new ServiceException("兑换积分必须大于 0");
        }
        if (product.getStock() == null || product.getStock() < 0)
        {
            throw new ServiceException("库存不能小于 0");
        }
        if (product.getCategoryId() == null)
        {
            throw new ServiceException("商品分类不能为空");
        }
        ShopCategory category = shopCategoryMapper.selectShopCategoryById(product.getCategoryId());
        if (category == null)
        {
            throw new ServiceException("商品分类不存在或已删除");
        }

        product.setCoverUrl(StringUtils.trim(product.getCoverUrl()));
        if (product.getOrderNum() == null)
        {
            product.setOrderNum(0);
        }
        if (StringUtils.isEmpty(product.getStatus()))
        {
            product.setStatus(ShopProduct.STATUS_NORMAL);
        }
        if (insert)
        {
            product.setSoldCount(0);
        }
    }
}
