package com.redshop.inventory.biz.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.inventory.biz.constant.MQConstants;
import com.redshop.inventory.biz.model.dto.InventoryStock2DbMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 库存变动落库消息生产者
 *
 * @author Jason Feng
 * @since 2026-12-02 16:25
 */
@Slf4j
@Component
public class InventoryMqProducer {

    @Resource
    private RocketMQTemplate rocketMQTemplate;

    /**
     * 发送库存变动落库消息（异步）
     *
     * @param mqDTO 变动内容
     */
    public void sendStockChange(InventoryStock2DbMqDTO mqDTO) {
        String payload = JSON.toJSONString(mqDTO);
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            rocketMQTemplate.asyncSend(MQConstants.TOPIC_INVENTORY_STOCK_2_DB, message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("==> 【库存落库】消息发送成功, payload: {}", payload);
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("==> 【库存落库】消息发送失败, payload: {}", payload, throwable);
                }
            });
        } catch (Exception e) {
            log.error("==> 【库存落库】消息发送异常, payload: {}", payload, e);
        }
    }
}
