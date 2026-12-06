package com.redshop.order.statemachine;

import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.persist.StateMachinePersister;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 *
 * @author Jason Feng
 * @since 2026-12-05 23:29
 */
@Slf4j
@Component
public class OrderStateMachineSender {

    // 状态机
    @Resource
    private StateMachine<OrderStatusEnum, OrderEventEnum> orderStateMachine;
    @Resource(name = "orderStateMachinePersister")
    private StateMachinePersister<OrderStatusEnum, OrderEventEnum, String> persister;

    /**
     * 发送订单事件，触发状态流转
     */
    public void sendEvent(String orderId, OrderEventEnum event, OrderTransitionDTO payload) {
        // 1. 恢复状态机（persist 操作本身是同步的，保持不变）
        try {
            persister.restore(orderStateMachine, orderId);
        } catch (Exception e) {
            log.info("订单 {} 无历史状态", orderId);
        }

        // 2. 构建 Message 并包装为 Mono
        Message<OrderEventEnum> message = MessageBuilder
                .withPayload(event)
                .setHeader(OrderTransitionDTO.HEADER, payload) // 可携带业务上下文
                .build();

        // 3. 响应式发送事件，并链式处理完成与错误
        orderStateMachine.sendEvent(Mono.just(message))
                .doOnComplete(() -> {
                    log.info("订单{} {}事件处理完成", orderId, event.getDesc());
                    // 4. 状态转换完成后，再执行持久化
                    try {
                        persister.persist(orderStateMachine, orderId);
                    } catch (Exception e) {
                        log.error("持久化失败", e);
                    }
                })
                .doOnError(e -> log.error("{}事件处理失败: {}", event.getDesc(), e.getMessage()))
                .subscribe(); // 触发执行
    }
}
