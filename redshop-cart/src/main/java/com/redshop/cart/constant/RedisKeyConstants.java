package com.redshop.cart.constant;

/**
 * Redis Key 常量
 * <p>
 * 每个用户拆成 4 个结构，统一用 {userId} 作为 hash tag，保证 Redis Cluster 下落在同一个槽，
 * 这样多 key 的 Lua 脚本才能正常执行：
 * <ul>
 *     <li>cart:{userId}:order  ZSet  member=skuId  score=加购时间（只做排序，与商品数据解耦）</li>
 *     <li>cart:{userId}:info   Hash  field=skuId value=商品信息 JSON（标题/图/价/店铺，变化很少）</li>
 *     <li>cart:{userId}:attr   Hash  field=skuId value=已选规格 JSON（改规格时变）</li>
 *     <li>cart:{userId}:qty    Hash  field=skuId value=数量（最频繁变更，单独 HSET 字段级更新）</li>
 * </ul>
 *
 * @author Jason Feng
 * @since 2026-11-29 20:10
 */
public class RedisKeyConstants {

    public static final String CART_KEY_PREFIX = "cart:";

    /**
     * 购物车缓存过期时间（秒），每次读写都会续期：30 天
     */
    public static final long CART_CACHE_EXPIRE_SECONDS = 30 * 24 * 60 * 60;

    /**
     * 排序 ZSet，member 为 skuId，score 为加购时间戳（毫秒）
     */
    public static String buildOrderKey(Long userId) {
        return CART_KEY_PREFIX + "{" + userId + "}:order";
    }

    /**
     * 商品信息 Hash
     */
    public static String buildInfoKey(Long userId) {
        return CART_KEY_PREFIX + "{" + userId + "}:info";
    }

    /**
     * 已选规格 Hash
     */
    public static String buildAttrKey(Long userId) {
        return CART_KEY_PREFIX + "{" + userId + "}:attr";
    }

    /**
     * 数量 Hash
     */
    public static String buildQtyKey(Long userId) {
        return CART_KEY_PREFIX + "{" + userId + "}:qty";
    }

    /**
     * 「已从 DB 加载过」标记
     */
    public static String buildLoadedKey(Long userId) {
        return CART_KEY_PREFIX + "{" + userId + "}:loaded";
    }
}
