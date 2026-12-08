package com.redshop.order.constant;

/**
 * Redis Key 常量类
 *
 * @author Jason Feng
 * @since 2026-02-01 11:19
 */
public class RedisKeyConstants {

    /**
     * 结算页快照 key 前缀
     */
    private static final String CHECKOUT_SNAPSHOT_KEY_PREFIX = "order:checkout:snapshot:";

    /**
     * 结算页快照 key 过期时间：10分钟
     */
    public static final Long CHECKOUT_SNAPSHOT_EXPIRE = 10 * 60L;

    /**
     * 下单幂等 key 前缀
     */
    private static final String SUBMIT_IDEMPOTENT_KEY = "order:submit:idem:";

    /**
     * 防重复下单 key 过期时间
     */
    public static final Long SUBMIT_IDEMPOTENT_EXPIRE = 10 * 60L;


    /**
     * 构建下单幂等 key（requestId 为必填，保证并发重复提交能被挡住）
     */
    public static String buildIdempotentKey(Long userId, String requestId) {
        return SUBMIT_IDEMPOTENT_KEY + userId + ":" + requestId;
    }

    /**
     * 构建结算页指纹 key
     */
    public static String buildCheckoutSnapshotKey(Long userId, String snapshotId) {
        return CHECKOUT_SNAPSHOT_KEY_PREFIX + userId + ":" + snapshotId;
    }

    // ==================== 订单查询缓存 ====================

    /**
     * 订单详情缓存：Hash，field=info 订单信息，field=status 订单状态
     */
    private static final String ORDER_KEY = "order:{orderId}";

    /**
     * 订单详情缓存字段：订单信息
     */
    public static final String ORDER_FIELD_INFO = "info";

    /**
     * 订单详情缓存字段：订单状态
     */
    public static final String ORDER_FIELD_STATUS = "status";

    /**
     * 用户订单列表索引：ZSet，member=orderId，score=创建时间；{status} 为 0 表示全部
     */
    private static final String ORDER_LIST_KEY = "order:list:{userId}:{status}";

    /**
     * 订单缓存过期时间（秒）：2 小时
     */
    public static final long ORDER_CACHE_EXPIRE_SECONDS = 2 * 60 * 60;

    /**
     * 列表空结果标记：key 存在表示「该用户该状态下确实没有订单」，用于防止缓存穿透
     */
    private static final String ORDER_LIST_EMPTY_KEY = "order:list:{userId}:{status}:empty";

    /**
     * 空结果标记过期时间（秒）：30 秒，保证新订单出现后最多 30 秒能被列表看到
     */
    public static final long ORDER_LIST_EMPTY_EXPIRE_SECONDS = 30;

    /**
     * 构建列表空结果标记 key
     */
    public static String buildOrderListEmptyKey(Long userId, Integer status) {
        return ORDER_LIST_EMPTY_KEY
                .replace("{userId}", String.valueOf(userId))
                .replace("{status}", String.valueOf(status == null ? 0 : status));
    }

    /**
     * 构建订单详情缓存 key
     */
    public static String buildOrderKey(Long orderId) {
        return ORDER_KEY.replace("{orderId}", String.valueOf(orderId));
    }

    /**
     * 构建用户订单列表索引 key
     *
     * @param userId 用户 ID
     * @param status 订单状态，0 表示全部
     */
    public static String buildOrderListKey(Long userId, Integer status) {
        return ORDER_LIST_KEY
                .replace("{userId}", String.valueOf(userId))
                .replace("{status}", String.valueOf(status == null ? 0 : status));
    }
}
