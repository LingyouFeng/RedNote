package com.redshop.cart.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.cart.constant.MQConstants;
import com.redshop.cart.model.dto.OrderCreatedMqDTO;
import com.redshop.cart.service.CartService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 订单创建后清理购物车
 * <p>
 * 消费订单模块的 OrderCreatedTopic（与订单关单是同一个 topic 的不同消费组）。
 * 幂等：按 skuId 删除，重复消费只会删不到东西。
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_ORDER_CREATED_CART,
        topic = MQConstants.TOPIC_ORDER_CREATED)
public class OrderCreatedCartConsumer implements RocketMQListener<String> {

    @Resource
    private CartService cartService;

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【订单创建-清理购物车】, {}...", body);

        OrderCreatedMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, OrderCreatedMqDTO.class);
        } catch (Exception e) {
            log.error("## 解析订单创建消息失败，丢弃, body: {}", body, e);
            return;
        }
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getUserId()) || CollUtil.isEmpty(mqDTO.getItems())) {
            log.warn("## 订单创建消息缺少必要字段，丢弃: {}", body);
            return;
        }

        List<Long> skuIds = mqDTO.getItems().stream()
                .map(OrderCreatedMqDTO.Item::getSkuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (skuIds.isEmpty()) {
            return;
        }
        int removed = cartService.clearBySkuIds(mqDTO.getUserId(), skuIds);
        log.info("## 清理购物车完成, userId: {}, 清理条数: {}", mqDTO.getUserId(), removed);
    }
}
