package com.redshop.product.biz.constant;

/**
 * Redis Key 常量类
 *
 * @author Jason Feng
 * @since 2026-11-27 22:18
 */
public class RedisKeyConstants {

    /**
     * 商品分类数据 KEY
     */
    public static final String PRODUCT_CATEGORIES_KEY = "product:categories";

    /**
     * 修改商品分类数据分布式锁 KEY
     */
    public static final String PRODUCT_UPDATE_CATEGORY_LOCK_KEY = "product:update:category:lock";
}
