package com.redshop.cart.constant;

/**
 * MQ 常量
 *
 * @author Jason Feng
 * @since 2026-11-29 20:10
 */
public interface MQConstants {

    /**
     * Topic: 购物车操作异步落库
     */
    String TOPIC_CART_OPERATE_2_DB = "CartOperate2DBTopic";
}
