package com.redshop.order.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderCloseMqDTO;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.statemachine.OrderStateMachineSender;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 超时关单消费者（延迟消息）
 *
 * @author Jason Feng
 * @since 2026-12-02 17:28
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_ORDER_CLOSE,
        topic = MQConstants.TOPIC_ORDER_CLOSE)
public class OrderCloseConsumer implements RocketMQListener<String> {

    @Resource
    private TradeOrderDOMapper tradeOrderDOMapper;
    @Resource
    private OrderStateMachineSender stateMachineSender;

    @Override
    public void onMessage(String body) {
        log.info("消费到了MQ【超时关单】, {}...", body);

        OrderCloseMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, OrderCloseMqDTO.class);
        } catch (Exception e) {
            log.error("解析超时关单消息失败，丢弃, body: {}", body, e);
            return;
        }
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo())) {
            log.warn("超时关单消息缺少父单号，丢弃: {}", body);
            return;
        }

        String tradeNo = mqDTO.getTradeNo();
        List<TradeOrderDO> orders = tradeOrderDOMapper.selectByTradeNo(tradeNo);
        if (CollUtil.isEmpty(orders)) {
            log.warn("超时关单：订单不存在, tradeNo: {}", tradeNo);
            return;
        }

        List<Long> closedOrderIds = new ArrayList<>();
        for (TradeOrderDO order : orders) {
            try {
                OrderTransitionDTO payload = OrderTransitionDTO.builder()
                        .userId(mqDTO.getUserId())
                        .tradeNo(order.getTradeNo())
                        .orderId(order.getOrderId())
                        .items(mqDTO.getItems())
                        .remark("超时未支付，系统自动关闭")
                        .build();
                boolean accepted = stateMachineSender.sendEvent(order.getOrderId(),
                        OrderStatusEnum.fromCode(order.getOrderStatus()), OrderEventEnum.TIMEOUT, payload);
                if (accepted) {
                    closedOrderIds.add(order.getOrderId());
                }

            } catch (Exception e) {
                // 并发下可能已被支付 / 取消，状态机或 CAS 会拒绝，跳过即可
                log.warn("超时关单跳过, orderId: {}, reason: {}", order.getOrderId(), e.getMessage());
            }
        }

        if (CollUtil.isEmpty(closedOrderIds)) {
            log.info("超时关单：没有需要关闭的订单（已支付/已取消）, tradeNo: {}", tradeNo);
            return;
        }
        log.info("超时关单完成, tradeNo: {}, 关闭订单: {}", tradeNo, closedOrderIds);
    }
}
