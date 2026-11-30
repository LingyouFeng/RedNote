package com.redshop.cart.consumer;

import com.alibaba.fastjson.JSON;
import com.redshop.cart.constant.MQConstants;
import com.redshop.cart.domain.mapper.CartDOMapper;
import com.redshop.cart.enums.CartOperateTypeEnum;
import com.redshop.cart.model.dto.CartOperateMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Objects;

/**
 * 购物车异步落库消费者
 * <p>
 * 消息里带的是「操作后的最终数量」，落库直接覆盖，不累加，因此重复消费、乱序都不会算错。
 * 消费失败抛异常交给 RocketMQ 重试，重试耗尽进入死信队列（由 CartDlqConsumer 记录告警日志）。
 *
 * @author Jason Feng
 * @since 2026-11-29 20:22
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_CART_2_DB,
        topic = MQConstants.TOPIC_CART_OPERATE_2_DB)
public class Cart2DBConsumer implements RocketMQListener<String> {

    @Resource
    private CartDOMapper cartDOMapper;

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【购物车落库】, {}...", body);

        CartOperateMqDTO operateMqDTO;
        try {
            operateMqDTO = JSON.parseObject(body, CartOperateMqDTO.class);
        } catch (Exception e) {
            log.error("## 解析购物车落库消息失败, body: {}", body, e);
            return;
        }

        if (Objects.isNull(operateMqDTO) || Objects.isNull(operateMqDTO.getUserId())
                || Objects.isNull(operateMqDTO.getOperateType())) {
            log.warn("## 购物车落库消息缺少必要字段, 直接丢弃: {}", body);
            return;
        }

        Long userId = operateMqDTO.getUserId();
        Integer operateType = operateMqDTO.getOperateType();

        try {
            if (CartOperateTypeEnum.UPSERT.getCode().equals(operateType)) {
                if (Objects.isNull(operateMqDTO.getSkuId()) || Objects.isNull(operateMqDTO.getQuantity())) {
                    log.warn("## UPSERT 消息缺少 skuId/quantity, 丢弃: {}", body);
                    return;
                }
                cartDOMapper.upsertQuantity(userId,
                        nullToZero(operateMqDTO.getStoreId()),
                        nullToZero(operateMqDTO.getSpuId()),
                        operateMqDTO.getSkuId(),
                        operateMqDTO.getQuantity());
            } else if (CartOperateTypeEnum.DELETE.getCode().equals(operateType)) {
                if (Objects.isNull(operateMqDTO.getSkuId())) {
                    log.warn("## DELETE 消息缺少 skuId, 丢弃: {}", body);
                    return;
                }
                cartDOMapper.deleteByUserIdAndSkuIds(userId, Collections.singletonList(operateMqDTO.getSkuId()));
            } else if (CartOperateTypeEnum.CLEAR.getCode().equals(operateType)) {
                cartDOMapper.deleteAllByUserId(userId);
            } else {
                log.warn("## 未知的购物车操作类型: {}, body: {}", operateType, body);
            }
        } catch (Exception e) {
            log.error("## 购物车落库失败, body: {}", body, e);
            // 抛出异常让 RocketMQ 重试，重试耗尽后进入死信队列
            throw e;
        }
    }

    private Long nullToZero(Long value) {
        return Objects.isNull(value) ? 0L : value;
    }
}
