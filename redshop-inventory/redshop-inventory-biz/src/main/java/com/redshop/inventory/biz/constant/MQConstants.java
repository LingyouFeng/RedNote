package com.redshop.inventory.biz.constant;

/**
 * MQ 常量
 *
 * @author Jason Feng
 * @since 2026-12-02 16:20
 */
public interface MQConstants {

    /**
     * Topic: 库存变更（订单服务 / 库存服务共同投递，统一由库存落库消费者处理）
     * <p>
     * tag 区分操作类型：PREDEDUCT 预扣、PAID 确认、CANCELLED 取消回滚、TIME_OUT 超时回滚、REFUND 退款回滚
     */
    String TOPIC_INVENTORY_STOCK_2_DB = "InventoryStock2DBTopic";

    /**
     * 消费组
     */
    String CONSUMER_GROUP_INVENTORY_STOCK_2_DB = "redshop_group_" + TOPIC_INVENTORY_STOCK_2_DB;

    /**
     * Tag: 下单预扣
     */
    String TAG_PREDEDUCT = "PREDEDUCT";
}
