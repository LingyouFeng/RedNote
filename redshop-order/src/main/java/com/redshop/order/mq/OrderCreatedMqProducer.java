package com.redshop.order.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 订单创建事件生产者
 * <p>
 * 事务消息：本地事务（{@link OrderCreatedTransactionListener}）负责建单，
 * 建单成功消息才投递给购物车、订单关单等下游消费组。
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@Slf4j
@Component
public class OrderCreatedMqProducer {

    @Resource(name = "orderCreatedRocketMQTemplate")
    private RocketMQTemplate orderCreatedRocketMQTemplate;

    /**
     * 发送订单创建事件事务消息
     *
     * @param mqDTO 下单消息
     */
    public void sendOrderCreated(OrderSubmitMqDTO mqDTO) {
        Message<String> message = MessageBuilder.withPayload(JSON.toJSONString(mqDTO)).build();
        TransactionSendResult sendResult = orderCreatedRocketMQTemplate.sendMessageInTransaction(
                MQConstants.TOPIC_ORDER_CREATED, message, mqDTO);
        if (sendResult == null
                || LocalTransactionState.ROLLBACK_MESSAGE.equals(sendResult.getLocalTransactionState())) {
            // 抛异常让外层下单消息重投，重新执行「建单 + 发事件」
            throw new IllegalStateException("订单创建事件事务消息回滚, tradeNo=" + mqDTO.getTradeNo());
        }
        log.info("==> 订单创建事件事务消息已提交, tradeNo: {}, msgId: {}", mqDTO.getTradeNo(), sendResult.getMsgId());
    }
}
