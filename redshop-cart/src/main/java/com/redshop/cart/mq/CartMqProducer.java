package com.redshop.cart.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.cart.constant.MQConstants;
import com.redshop.cart.model.dto.CartOperateMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 购物车落库消息生产者
 * <p>
 * 所有写操作都是「先写 Redis（快速返回） -> 再异步发 MQ 落库」，
 * 发送失败按约定只打日志，不影响用户操作。
 *
 * @author Jason Feng
 * @since 2026-11-29 20:20
 */
@Slf4j
@Component
public class CartMqProducer {

    @Resource
    private RocketMQTemplate rocketMQTemplate;

    /**
     * 发送购物车操作消息
     *
     * @param operateMqDTO 操作消息
     */
    public void send(CartOperateMqDTO operateMqDTO) {
        String payload = JSON.toJSONString(operateMqDTO);
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            rocketMQTemplate.asyncSend(MQConstants.TOPIC_CART_OPERATE_2_DB, message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("==> 【购物车落库】消息发送成功, payload: {}", payload);
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("==> 【购物车落库】消息发送失败, payload: {}", payload, throwable);
                }
            });
        } catch (Exception e) {
            log.error("==> 【购物车落库】消息发送异常, payload: {}", payload, e);
        }
    }
}
