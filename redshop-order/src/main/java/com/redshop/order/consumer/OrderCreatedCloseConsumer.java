package com.redshop.order.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import com.redshop.order.mq.OrderMqProducer;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 订单创建后注册超时关单
 * <p>
 * 消费 OrderCreatedTopic，发送 30 分钟延迟关单消息。
 * 重复消费会重复发延迟消息，超时事件由状态机 CAS 保证只生效一次。
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_ORDER_CREATED_CLOSE,
        topic = MQConstants.TOPIC_ORDER_CREATED)
public class OrderCreatedCloseConsumer implements RocketMQListener<String> {

    @Resource
    private OrderMqProducer orderMqProducer;

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【订单创建-注册关单】, {}...", body);

        OrderSubmitMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, OrderSubmitMqDTO.class);
        } catch (Exception e) {
            log.error("## 解析订单创建消息失败，丢弃, body: {}", body, e);
            return;
        }
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo()) || CollUtil.isEmpty(mqDTO.getItems())) {
            log.warn("## 订单创建消息缺少必要字段，丢弃: {}", body);
            return;
        }

        List<InventoryItemReqDTO> items = mqDTO.getItems().stream()
                .map(item -> InventoryItemReqDTO.builder()
                        .skuId(item.getSkuId())
                        .quantity(item.getQuantity())
                        .build())
                .toList();
        orderMqProducer.sendOrderCloseDelayMessage(mqDTO.getTradeNo(), mqDTO.getUserId(), items);
    }
}
