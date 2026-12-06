package com.redshop.order.statemachine;

import com.alibaba.fastjson.JSON;
import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.service.OrderDomainService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.statemachine.annotation.OnTransition;
import org.springframework.statemachine.annotation.WithStateMachine;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 订单状态监听器
 *
 * @author Jason Feng
 * @since 2026-12-04 17:40
 */
@Slf4j
@Component
@WithStateMachine
public class OrderStateMachineListener {

    @Resource
    private OrderDomainService orderDomainService;

    /**
     * 支付：待付款 -> 待发货
     */
    @OnTransition(source = "CREATED", target = "PAID")
    public void onPaid(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[订单状态机监听] 待付款 -> 待发货, payload: {}", JSON.toJSONString(payload));
        orderDomainService.payOrder(payload);
    }

    /**
     * 取消：待付款 -> 已取消
     */
    @OnTransition(source = "CREATED", target = "CANCELLED")
    public void onCancelled(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[订单状态机监听] 待付款 -> 已取消, payload: {}", JSON.toJSONString(payload));
        orderDomainService.cancelOrder(payload);
    }

    /**
     * 超时：待付款 -> 已超时
     */
    @OnTransition(source = "CREATED", target = "TIME_OUT")
    public void onTimeout(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 待付款 -> 已超时, payload: {}", JSON.toJSONString(payload));
        orderDomainService.timeoutOrder(payload);
    }

    /**
     * 发货：待发货 -> 已发货
     */
    @OnTransition(source = "PAID", target = "DELIVERY")
    public void onDelivered(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 待发货 -> 已发货, payload: {}", JSON.toJSONString(payload));
        orderDomainService.deliverOrder(payload);
    }

    /**
     * 签收：已发货 -> 已签收
     */
    @OnTransition(source = "DELIVERY", target = "SIGNED")
    public void onSigned(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 已发货 -> 已签收, payload: {}", JSON.toJSONString(payload));
        orderDomainService.signOrder(payload);
    }

    /**
     * 拒收：已发货 -> 已拒收
     */
    @OnTransition(source = "DELIVERY", target = "REFUSED")
    public void onRefused(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 已发货 -> 已拒收, payload: {}", JSON.toJSONString(payload));
        orderDomainService.refuseOrder(payload);
    }

    /**
     * 完成：已签收 -> 已完成
     */
    @OnTransition(source = "SIGNED", target = "FINISH")
    public void onFinished(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 已发货 -> 已完成, payload: {}", JSON.toJSONString(payload));
        orderDomainService.finishOrder(payload);
    }

    /**
     * 退款（从已支付）：已支付 -> 已退费
     */
    @OnTransition(source = "PAID", target = "REFUND")
    public void onRefundedFromPaid(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 已支付 -> 已退费, payload: {}", JSON.toJSONString(payload));
        orderDomainService.refundOrderFromPaid(payload);
    }

    /**
     * 退款（从已拒收）：已拒收 -> 已退费
     */
    @OnTransition(source = "REFUSED", target = "REFUND")
    public void onRefundedFromRefused(Message<OrderEventEnum> message) {
        OrderTransitionDTO payload = payload(message);
        log.info("[状态机监听] 已拒收 -> 已退费, payload: {}", JSON.toJSONString(payload));
        orderDomainService.refundOrderFromRefused(payload);
    }

    /**
     * 从消息头取业务上下文
     */
    private OrderTransitionDTO payload(Message<OrderEventEnum> message) {
        Object header = message.getHeaders().get(OrderTransitionDTO.HEADER);
        if (!(header instanceof OrderTransitionDTO payload) || Objects.isNull(payload.getOrderId())) {
            throw new IllegalArgumentException("订单状态流转缺少业务上下文");
        }
        return payload;
    }
}
