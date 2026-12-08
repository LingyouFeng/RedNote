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
     * Topic: 订单创建事件（事务消息，本地事务=建单；购物车、关单等下游按消费组订阅）
     */
    String TOPIC_ORDER_CREATED = "OrderCreatedTopic";

    /**
     * 消费组：订单创建后注册超时关单
     */
    String CONSUMER_GROUP_ORDER_CREATED_CLOSE = "redshop_group_order_created_close";

    /**
     * Topic: 库存变更（事务消息，订单状态落库成功后投递，由库存落库消费者统一处理）
     * <p>
     * 与库存服务自身的预扣落库消息共用一个 topic，tag 区分操作类型。
     */
    String TOPIC_INVENTORY_STOCK_2_DB = "InventoryStock2DBTopic";

    /**
     * Tag: 支付成功 -> 库存确认（占用转已售）
     */
    String TAG_INVENTORY_PAID = "PAID";

    /**
     * Tag: 取消 -> 库存回滚（占用转可售）
     */
    String TAG_INVENTORY_CANCELLED = "CANCELLED";

    /**
     * Tag: 超时 -> 库存回滚（占用转可售）
     */
    String TAG_INVENTORY_TIME_OUT = "TIME_OUT";

    /**
     * Tag: 退款 -> 库存回滚（已售转可售）
     */
    String TAG_INVENTORY_REFUND = "REFUND";

    /**
     * 延迟等级：RocketMQ 默认 level 16 = 30 分钟
     */
    int ORDER_CLOSE_DELAY_LEVEL = 16;
}
