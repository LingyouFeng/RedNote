package com.redshop.cart.consumer;

import com.redshop.cart.constant.MQConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 购物车落库死信队列消费者
 * <p>
 * 落库消息经 RocketMQ 重试耗尽（默认 16 次）后进入 %DLQ%{消费组}。
 * 死信不做自动补偿，仅记录 ERROR 日志供监控告警 + 人工介入（或等待对账任务以 Redis 为准修复），
 * 因此消费失败也不抛异常——死信消费者自身再重试、再进死信只会形成循环。
 *
 * @author Jason Feng
 * @since 2026-11-30 10:35
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_CART_2_DB + "_dlq",
        topic = MQConstants.DLQ_TOPIC_CART_2_DB)
public class CartDlqConsumer implements RocketMQListener<String> {

    @Override
    public void onMessage(String body) {
        log.error("## 【购物车落库死信】消息重试耗尽进入死信队列, 请人工介入或等待对账修复, body: {}", body);
    }
}
