package com.redshop.cart.constant;

/**
 * Redis Key 常量
 *
 * @author Jason Feng
 * @since 2026-11-29 20:10
 */
public class RedisKeyConstants {

    /**
     * 购物车 ZSet 前缀，完整 key：cart:{userId}
     * <p>
     * - member：购物车项 JSON（商品信息 + 数量）
     * - score：加购时间戳（毫秒）
     */
    public static final String CART_KEY_PREFIX = "cart:";

    /**
     * 该用户购物车已从 DB 加载过的标记 key 前缀
     */
    private static final String CART_LOADED_KEY_SUFFIX = "cart:loaded:";

    /**
     * 购物车缓存过期时间（秒），每次读写都会续期：30 天
     */
    public static final long CART_CACHE_EXPIRE_SECONDS = 30 * 24 * 60 * 60;

    /**
     * 拼接用户的购物车 key
     *
     * @param userId 用户 ID
     * @return Redis key
     */
    public static String buildCartKey(Long userId) {
        return CART_KEY_PREFIX + userId;
    }

    /**
     * 拼接用户的购物是否从 DB 加载过的标记 key
     *
     * @param userId 用户 ID
     * @return Redis key
     */
    public static String buildLoadedKey(Long userId) {
        return RedisKeyConstants.CART_LOADED_KEY_SUFFIX + userId;
    }
}
