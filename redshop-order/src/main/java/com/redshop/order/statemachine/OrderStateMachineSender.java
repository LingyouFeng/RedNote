package com.redshop.order.statemachine;

import com.rednote.common.exception.BusinessException;
import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderResultCodeEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.service.OrderDomainService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.StateMachineEventResult;
import org.springframework.statemachine.config.StateMachineFactory;
import org.springframework.statemachine.support.DefaultStateMachineContext;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 订单状态机发送器
 * <p>
 * 状态由调用方传入（调用方从缓存/DB 拿到订单后直接给），这里不再自己查库、也不做 Redis 持久化。
 * 使用 Spring StateMachine 4.x 的响应式 API（startReactively / stopReactively /
 * resetStateMachineReactively / sendEventCollect），避免已废弃的 start/stop/sendEvent 同步方法。
 * <p>
 * 状态机本身按请求创建，同步链路在最后 block 一次拿结果，并发安全由订单状态 CAS 落库保证。
 *
 * @author Jason Feng
 * @since 2026-12-05 23:29
 */
@Slf4j
@Component
public class OrderStateMachineSender {

    /**
     * 状态机 id
     */
    public static final String MACHINE_ID = "orderStateMachine";

    @Resource
    private StateMachineFactory<OrderStatusEnum, OrderEventEnum> orderStateMachineFactory;

    @Resource
    private OrderDomainService orderDomainService;

    /**
     * 发送订单事件，触发状态流转
     *
     * @param orderId       订单号
     * @param currentStatus 当前状态（调用方从缓存或 DB 拿到）
     * @param event         事件
     * @param payload       业务上下文
     * @return true 流转已执行；false 当前状态不接受该事件
     */
    public boolean sendEvent(Long orderId, OrderStatusEnum currentStatus, OrderEventEnum event,
                             OrderTransitionDTO payload) {
        // factory 每次返回新实例，实例之间互不影响
        StateMachine<OrderStatusEnum, OrderEventEnum> stateMachine =
                orderStateMachineFactory.getStateMachine(MACHINE_ID);
        OrderStateMachineListener listener = new OrderStateMachineListener(orderDomainService, payload);
        try {
            // 1. 停止 -> 挂监听器 -> 重置到调用方给的状态 -> 启动
            stateMachine.stopReactively().block();
            stateMachine.addStateListener(listener);
            stateMachine.getStateMachineAccessor().doWithAllRegions(accessor ->
                    accessor.resetStateMachineReactively(
                            new DefaultStateMachineContext<>(currentStatus, null, null, null)).block());
            stateMachine.startReactively().block();

            // 2. 发送事件（sendEventCollect 会等事件处理完再返回结果）
            Message<OrderEventEnum> message = MessageBuilder
                    .withPayload(event)
                    .setHeader(OrderTransitionDTO.HEADER, payload)
                    .build();
            List<StateMachineEventResult<OrderStatusEnum, OrderEventEnum>> results =
                    stateMachine.sendEventCollect(Mono.just(message)).block();

            boolean accepted = results != null && results.stream()
                    .anyMatch(result -> StateMachineEventResult.ResultType.ACCEPTED == result.getResultType());

            // 3. 领域调用异常优先抛出
            if (listener.getError() instanceof BusinessException businessException) {
                throw businessException;
            }
            if (listener.getError() != null) {
                log.error("==> 订单状态流转处理异常, orderId: {}, currentStatus: {}, event: {}",
                        orderId, currentStatus, event, listener.getError());
                throw new BusinessException(OrderResultCodeEnum.SUBMIT_FAIL);
            }
            if (!accepted) {
                log.warn("==> 订单状态流转被拒绝, orderId: {}, currentStatus: {}, event: {}",
                        orderId, currentStatus, event);
                return false;
            }
            log.info("==> 订单状态流转已提交, orderId: {}, currentStatus: {}, event: {}",
                    orderId, currentStatus, event);
            return true;
        } finally {
            try {
                stateMachine.stopReactively().block();
            } catch (Exception e) {
                log.warn("==> 订单状态机停止异常, orderId: {}", orderId, e);
            }
        }
    }
}
