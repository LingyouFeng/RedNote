package com.redshop.order.config;

import org.apache.rocketmq.spring.annotation.ExtRocketMQTemplateConfiguration;
import org.apache.rocketmq.spring.core.RocketMQTemplate;

/**
 * 库存变更事务消息专用的 RocketMQTemplate
 * <p>
 * 一个 RocketMQTemplate 只能注册一个事务监听器，而默认 template 已经被下单事务消息占用，
 * 所以这里用独立的 producer group 再起一个 template，给库存变更事务消息使用。
 *
 * @author Jason Feng
 * @since 2026-12-07 09:35
 */
@ExtRocketMQTemplateConfiguration(group = "redshop_inventory_tx_group")
public class InventoryRocketMQTemplate extends RocketMQTemplate {
}
