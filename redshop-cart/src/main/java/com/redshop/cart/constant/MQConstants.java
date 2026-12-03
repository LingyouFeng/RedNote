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

    /**
     * 消费组：购物车操作异步落库
     */
    String CONSUMER_GROUP_CART_2_DB = "redshop_group_" + TOPIC_CART_OPERATE_2_DB;

    /**
     * 死信 Topic：RocketMQ 的死信队列命名固定为 %DLQ%{消费组}，
     * 落库消息重试耗尽（默认 16 次）后进入该 Topic，由 CartDlqConsumer 消费补偿
     */
    String DLQ_TOPIC_CART_2_DB = "%DLQ%" + CONSUMER_GROUP_CART_2_DB;

    /**
     * 消费组：购物车操作异步落库死信
     */
    String CONSUMER_GROUP_DLQ_CART_2_DB = MQConstants.CONSUMER_GROUP_CART_2_DB + "_dlq";

    /**
     * Topic: 下单成功后清理已购商品（订单服务投递）
     */
    String TOPIC_CLEAR_CART = "ClearCartTopic";

    /**
     * 消费组：清理已购商品
     */
    String CONSUMER_GROUP_CLEAR_CART = "redshop_group_" + TOPIC_CLEAR_CART;
}
