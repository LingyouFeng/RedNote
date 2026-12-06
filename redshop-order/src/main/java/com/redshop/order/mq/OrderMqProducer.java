package com.redshop.order.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.model.dto.OrderClearCartMqDTO;
import com.redshop.order.model.dto.OrderCloseMqDTO;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 订单 MQ 生产者
 *
 * @author Jason Feng
 * @since 2026-12-02 17:20
 */
@Slf4j
@Component
public class OrderMqProducer {

    @Resource
    private RocketMQTemplate rocketMQTemplate;

    /**
     * 发送下单事务消息
     * <p>
     * 本地事务（{@link OrderSubmitTransactionListener}）只写 order_submit_log，
     * 真正建单在消费端完成，因此下单接口的 RT 不受 DB 写影响。
     *
     * @param mqDTO 下单消息
     * @return 事务消息发送结果
     */
    public TransactionSendResult sendSubmitMessage(OrderSubmitMqDTO mqDTO) {
        String payload = JSON.toJSONString(mqDTO);
        Message<String> message = MessageBuilder.withPayload(payload).build();
        return rocketMQTemplate.sendMessageInTransaction(MQConstants.TOPIC_ORDER_SUBMIT, message, mqDTO);
    }

    /**
     * 发送超时关单延迟消息（延迟 30 分钟）
     *
     * @param tradeNo 父单号
     */
    public void sendOrderCloseDelayMessage(String tradeNo, Long userId, List<InventoryItemReqDTO> items) {
        String payload = JSON.toJSONString(OrderCloseMqDTO.builder()
                .tradeNo(tradeNo).userId(userId).items(items).build());
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            SendResult sendResult = rocketMQTemplate.syncSend(MQConstants.TOPIC_ORDER_CLOSE, message,
                    3000, MQConstants.ORDER_CLOSE_DELAY_LEVEL);
            log.info("==> 【超时关单】延迟消息发送成功, tradeNo: {}, msgId: {}", tradeNo, sendResult.getMsgId());
        } catch (Exception e) {
            log.error("==> 【超时关单】延迟消息发送失败, tradeNo: {}", tradeNo, e);
        }
    }

    /**
     * 发送清理购物车消息
     *
     * @param userId 买家
     * @param skuIds 已下单的 SKU
     */
    public void sendClearCartMessage(Long userId, List<Long> skuIds) {
        String payload = JSON.toJSONString(OrderClearCartMqDTO.builder()
                .userId(userId)
                .skuIds(skuIds)
                .build());
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            rocketMQTemplate.asyncSend(MQConstants.TOPIC_CLEAR_CART, message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("==> 【清空购物车】消息发送成功, userId: {}", userId);
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("==> 【清空购物车】消息发送失败, userId: {}, skuIds: {}", userId, skuIds, throwable);
                }
            });
        } catch (Exception e) {
            log.error("==> 【清空购物车】消息发送异常, userId: {}, skuIds: {}", userId, skuIds, e);
        }
    }
}
