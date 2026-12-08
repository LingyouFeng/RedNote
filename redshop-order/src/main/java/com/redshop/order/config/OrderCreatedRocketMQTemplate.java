package com.redshop.order.config;

import org.apache.rocketmq.spring.annotation.ExtRocketMQTemplateConfiguration;
import org.apache.rocketmq.spring.core.RocketMQTemplate;

/**
 * 订单创建事件事务消息专用 RocketMQTemplate
 * <p>
 * 一个 RocketMQTemplate 只能注册一个事务监听器：
 * 默认 template 已被下单事务消息占用、inventoryRocketMQTemplate 被库存变更占用，
 * 所以这里用独立 producer group 再起一个，给「建单 + OrderCreatedTopic」使用。
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@ExtRocketMQTemplateConfiguration(group = "redshop_order_created_tx_group")
public class OrderCreatedRocketMQTemplate extends RocketMQTemplate {
}
