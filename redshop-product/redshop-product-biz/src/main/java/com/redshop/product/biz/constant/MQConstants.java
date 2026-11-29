package com.redshop.product.biz.constant;

/**
 * MQ 常量
 *
 * @author Jason Feng
 * @since 2026-11-28 21:19
 */
public interface MQConstants {

    /**
     * Topic 主题：更新商品分类本地缓存（广播）
     */
    String TOPIC_UPDATE_PRODUCT_CATEGORY_LOCAL_CACHE = "UpdateProductCategoryLocalCacheTopic";
}
