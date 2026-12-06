package com.redshop.order.constant;

/**
 * MQ 常量
 *
 * @author Jason Feng
 * @since 2026-12-02 16:55
 */
public interface MQConstants {

    /**
     * Topic: 下单（事务消息，消费端建单 + 清购物车 + 发关单延迟消息）
     */
    String TOPIC_ORDER_SUBMIT = "OrderSubmitTopic";

    /**
     * 消费组：下单
     */
    String CONSUMER_GROUP_ORDER_SUBMIT = "redshop_group_" + TOPIC_ORDER_SUBMIT;

    /**
     * Topic: 待支付订单超时关闭（延迟消息）
     */
    String TOPIC_ORDER_CLOSE = "OrderCloseTopic";

    /**
     * 消费组：超时关单
     */
    String CONSUMER_GROUP_ORDER_CLOSE = "redshop_group_" + TOPIC_ORDER_CLOSE;

    /**
     * Topic: 下单成功后清理购物车（由购物车服务消费）
     */
    String TOPIC_CLEAR_CART = "ClearCartTopic";

    /**
     * 延迟等级：RocketMQ 默认 level 16 = 30 分钟
     */
    int ORDER_CLOSE_DELAY_LEVEL = 16;
}
