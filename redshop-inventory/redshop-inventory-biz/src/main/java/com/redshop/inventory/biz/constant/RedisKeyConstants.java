package com.redshop.inventory.biz.constant;

/**
 * Redis Key 常量
 *
 * @author Jason Feng
 * @since 2026-12-02 09:50
 */
public class RedisKeyConstants {

    public static final String INVENTORY_SKU_BUCKET_KEY = "inventory:{skuId}:bucket";

    /**
     * SKU 已售数量与余量状态缓存（商品详情页高频读）
     */
    public static final String INVENTORY_SKU_SOLD_KEY = "inventory:{skuId}:sold";

    /**
     * 库存缓存过期时间（秒）：30 天
     */
    public static final long INVENTORY_SKU_BUCKET_EXPIRE_SECONDS = 30 * 24 * 60 * 60;

    /**
     * 构建库存缓存分桶 key
     */
    public static String buildInventorySkuBucketKey(Long skuId) {
        return INVENTORY_SKU_BUCKET_KEY.replace("{skuId}", String.valueOf(skuId));
    }

    /**
     * 构建 SKU 已售数量缓存 key
     */
    public static String buildInventorySkuSoldKey(Long skuId) {
        return INVENTORY_SKU_SOLD_KEY.replace("{skuId}", String.valueOf(skuId));
    }
}
