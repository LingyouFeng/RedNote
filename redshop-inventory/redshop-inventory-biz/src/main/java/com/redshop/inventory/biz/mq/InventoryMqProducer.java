package com.redshop.inventory.biz.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.mq.InventoryChangeMqDTO;
import com.redshop.inventory.biz.constant.MQConstants;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 库存变更消息生产者
 * <p>
 * 库存服务自身只发「预扣」消息（预扣需要同步返回结果，所以还是 RPC + MQ 落库），
 * 支付 / 取消 / 超时 / 退款的消息由订单服务直接投递到同一个 topic。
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
     * 发送库存变更消息（异步）
     *
     * @param mqDTO 变更内容
     * @param tag   操作类型标签
     */
    public void sendStockChange(InventoryChangeMqDTO mqDTO, String tag) {
        String payload = JSON.toJSONString(mqDTO);
        String destination = MQConstants.TOPIC_INVENTORY_STOCK_2_DB + ":" + tag;
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            rocketMQTemplate.asyncSend(destination, message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("==> 【库存变更】消息发送成功, payload: {}", payload);
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("==> 【库存变更】消息发送失败, payload: {}", payload, throwable);
                }
            });
        } catch (Exception e) {
            log.error("==> 【库存变更】消息发送异常, payload: {}", payload, e);
        }
    }
}
