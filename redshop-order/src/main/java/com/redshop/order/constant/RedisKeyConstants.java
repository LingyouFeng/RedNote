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
}
