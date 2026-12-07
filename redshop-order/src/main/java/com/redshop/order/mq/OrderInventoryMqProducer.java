package com.redshop.order.mq;

import com.alibaba.fastjson.JSON;
import com.rednote.common.exception.BusinessException;
import com.redshop.inventory.api.dto.mq.InventoryChangeMqDTO;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.enums.OrderResultCodeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 库存变更消息生产者
 * <p>
 * 1. 状态机触发的支付 / 取消 / 超时 / 退款：发事务消息，本地事务负责订单状态落库；
 * 2. 下单失败补偿：订单还没建，直接发普通消息回滚库存。
 * 两种消息都投递到库存模块的同一个 topic，由库存落库消费者统一处理。
 *
 * @author Jason Feng
 * @since 2026-12-07 09:36
 */
@Slf4j
@Component
public class OrderInventoryMqProducer {

    @Resource
    private RocketMQTemplate rocketMQTemplate;

    @Resource(name = "inventoryRocketMQTemplate")
    private RocketMQTemplate inventoryRocketMQTemplate;

    /**
     * 发送库存变更事务消息（本地事务 = 订单状态落库）
     *
     * @param mqDTO 库存变更内容
     * @param tag   订单状态标签，见 MQConstants 中的 TAG_INVENTORY_*
     */
    public void sendInventoryChange(InventoryChangeMqDTO mqDTO, String tag) {
        String destination = MQConstants.TOPIC_INVENTORY_STOCK_2_DB + ":" + tag;
        Message<String> message = MessageBuilder.withPayload(JSON.toJSONString(mqDTO)).build();
        try {
            // 本地事务 = 订单状态落库，本地事务成功才提交消息
            TransactionSendResult sendResult = inventoryRocketMQTemplate.sendMessageInTransaction(destination, message, mqDTO);
            if (sendResult == null
                    || LocalTransactionState.ROLLBACK_MESSAGE.equals(sendResult.getLocalTransactionState())) {
                log.warn("==> 库存变更事务消息被回滚, orderId: {}, tag: {}", mqDTO.getOrderId(), tag);
                throw new BusinessException(OrderResultCodeEnum.ORDER_STATUS_ILLEGAL);
            }
            log.info("==> 库存变更事务消息发送成功, orderId: {}, tag: {}, msgId: {}",
                    mqDTO.getOrderId(), tag, sendResult.getMsgId());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("==> 库存变更事务消息发送异常, orderId: {}, tag: {}", mqDTO.getOrderId(), tag, e);
            throw new BusinessException(OrderResultCodeEnum.SUBMIT_FAIL);
        }
    }

    /**
     * 发送库存变更普通消息（用于下单失败补偿，此时订单尚未创建，不能用事务消息）
     */
    public void sendInventoryChangeAsync(InventoryChangeMqDTO mqDTO, String tag) {
        String destination = MQConstants.TOPIC_INVENTORY_STOCK_2_DB + ":" + tag;
        String payload = JSON.toJSONString(mqDTO);
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            rocketMQTemplate.asyncSend(destination, message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("==> 库存变更补偿消息发送成功, tradeNo: {}, tag: {}", mqDTO.getTradeNo(), tag);
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("==> 库存变更补偿消息发送失败, tradeNo: {}, tag: {}", mqDTO.getTradeNo(), tag, throwable);
                }
            });
        } catch (Exception e) {
            log.error("==> 库存变更补偿消息发送异常, tradeNo: {}, tag: {}", mqDTO.getTradeNo(), tag, e);
        }
    }
}
