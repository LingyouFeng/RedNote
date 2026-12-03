package com.redshop.inventory.biz.constant;

/**
 * MQ 常量
 *
 * @author Jason Feng
 * @since 2026-12-02 16:20
 */
public interface MQConstants {

    /**
     * Topic: 库存变动异步落库（预扣 / 确认 / 回滚）
     */
    String TOPIC_INVENTORY_STOCK_2_DB = "InventoryStock2DBTopic";

    /**
     * 消费组
     */
    String CONSUMER_GROUP_INVENTORY_STOCK_2_DB = "redshop_group_" + TOPIC_INVENTORY_STOCK_2_DB;
}
