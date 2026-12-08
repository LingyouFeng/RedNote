package com.redshop.order.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import com.redshop.order.mq.OrderCreatedMqProducer;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 下单消费者
 * <p>
 * 只负责触发「建单事务消息」：本地事务建单，COMMIT 后 OrderCreatedTopic 才投递。
 * 建单、清购物车、注册关单三个动作由此串起来：
 * <pre>
 * OrderSubmitTopic（本地事务=写 submit_log）
 *   -> 本消费者
 *        -> OrderCreatedTopic 事务消息（本地事务=建单）
 *             -> 购物车消费组：清购物车
 *             -> 订单关单消费组：发超时关单延迟消息
 * </pre>
 * 幂等：订单已存在时本地事务仍返回 COMMIT，保证事件至少投递一次；下游各自幂等。
 *
 * @author Jason Feng
 * @since 2026-12-02 17:25
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_ORDER_SUBMIT,
        topic = MQConstants.TOPIC_ORDER_SUBMIT)
public class OrderSubmitConsumer implements RocketMQListener<String> {

    @Resource
    private OrderCreatedMqProducer orderCreatedMqProducer;

    @Override
    public void onMessage(String body) {
        log.info("消费到了MQ【下单】, {}...", body);

        OrderSubmitMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, OrderSubmitMqDTO.class);
        } catch (Exception e) {
            log.error("解析下单消息失败，丢弃, body: {}", body, e);
            return;
        }
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo()) || CollUtil.isEmpty(mqDTO.getItems())) {
            log.warn("下单消息缺少必要字段，丢弃: {}", body);
            return;
        }

        // 发送创建事件事务消息：本地事务建单，失败会抛异常让本条消息重投
        orderCreatedMqProducer.sendOrderCreated(mqDTO);
        log.info("## 下单成功, tradeNo: {}", mqDTO.getTradeNo());
    }
}
