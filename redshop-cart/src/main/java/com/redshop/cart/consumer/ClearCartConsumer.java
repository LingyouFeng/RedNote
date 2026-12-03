package com.redshop.cart.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.cart.constant.MQConstants;
import com.redshop.cart.model.dto.ClearCartMqDTO;
import com.redshop.cart.service.CartService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 下单成功后清理购物车
 * <p>
 * 幂等：按 skuId 删除，重复消费只会删不到东西，不会产生副作用。
 *
 * @author Jason Feng
 * @since 2026-12-02 16:40
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_CLEAR_CART,
        topic = MQConstants.TOPIC_CLEAR_CART)
public class ClearCartConsumer implements RocketMQListener<String> {

    @Resource
    private CartService cartService;

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【下单后清理购物车】, {}...", body);

        ClearCartMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, ClearCartMqDTO.class);
        } catch (Exception e) {
            log.error("## 解析清理购物车消息失败，丢弃, body: {}", body, e);
            return;
        }

        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getUserId())
                || CollUtil.isEmpty(mqDTO.getSkuIds())) {
            log.warn("## 清理购物车消息缺少必要字段，丢弃: {}", body);
            return;
        }

        int removed = cartService.clearBySkuIds(mqDTO.getUserId(), mqDTO.getSkuIds());
        log.info("## 清理购物车完成, userId: {}, 清理条数: {}", mqDTO.getUserId(), removed);
    }
}
