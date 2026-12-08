package com.redshop.order.statemachine;

import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.service.OrderDomainService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.statemachine.listener.StateMachineListenerAdapter;
import org.springframework.statemachine.state.State;
import org.springframework.statemachine.transition.Transition;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 订单状态机监听器
 * <p>
 * 每次流转由 {@link OrderStateMachineSender} 创建一个实例，持有本次业务上下文，线程安全。
 * 一个流转一个方法，用 {@link OrderTransition} 声明 (from, to)；
 * 方法内只做一件事：调用领域服务。异常暂存在实例里，由发送方统一抛出。
 *
 * @author Jason Feng
 * @since 2026-12-04 17:40
 */
@Slf4j
public class OrderStateMachineListener extends StateMachineListenerAdapter<OrderStatusEnum, OrderEventEnum> {

    private final OrderDomainService orderDomainService;

    private final OrderTransitionDTO payload;

    /**
     * 领域调用异常，供发送方读取
     */
    @Getter
    private volatile Exception error;

    public OrderStateMachineListener(OrderDomainService orderDomainService, OrderTransitionDTO payload) {
        this.orderDomainService = orderDomainService;
        this.payload = payload;
    }

    @Override
    public void transition(Transition<OrderStatusEnum, OrderEventEnum> transition) {
        State<OrderStatusEnum, OrderEventEnum> source = transition.getSource();
        State<OrderStatusEnum, OrderEventEnum> target = transition.getTarget();
        if (source == null || target == null) {
            return;
        }
        OrderStatusEnum from = source.getId();
        OrderStatusEnum to = target.getId();
        log.info("[订单状态机] {} -> {}, orderId: {}", from, to, payload.getOrderId());

        Method handler = HandlerHolder.HANDLERS.get(new TransitionKey(from, to));
        if (handler == null) {
            log.warn("[订单状态机] 未配置流转处理器, {} -> {}", from, to);
            return;
        }
        try {
            handler.invoke(this, payload);
        } catch (InvocationTargetException e) {
            this.error = e.getTargetException() instanceof Exception exception ? exception : e;
            log.error("[订单状态机] 流转处理失败, {} -> {}, orderId: {}", from, to, payload.getOrderId(), this.error);
        } catch (Exception e) {
            this.error = e;
            log.error("[订单状态机] 流转处理异常, {} -> {}, orderId: {}", from, to, payload.getOrderId(), e);
        }
    }

    /**
     * 支付：待付款 -> 待发货
     */
    @OrderTransition(from = OrderStatusEnum.CREATED, to = OrderStatusEnum.PAID)
    public void onPaid(OrderTransitionDTO payload) {
        orderDomainService.payOrder(payload);
    }

    /**
     * 取消：待付款 -> 已取消
     */
    @OrderTransition(from = OrderStatusEnum.CREATED, to = OrderStatusEnum.CANCELLED)
    public void onCancelled(OrderTransitionDTO payload) {
        orderDomainService.cancelOrder(payload);
    }

    /**
     * 超时：待付款 -> 已超时
     */
    @OrderTransition(from = OrderStatusEnum.CREATED, to = OrderStatusEnum.TIME_OUT)
    public void onTimeout(OrderTransitionDTO payload) {
        orderDomainService.timeoutOrder(payload);
    }

    /**
     * 发货：待发货 -> 已发货
     */
    @OrderTransition(from = OrderStatusEnum.PAID, to = OrderStatusEnum.DELIVERY)
    public void onDelivered(OrderTransitionDTO payload) {
        orderDomainService.deliverOrder(payload);
    }

    /**
     * 签收：已发货 -> 已签收
     */
    @OrderTransition(from = OrderStatusEnum.DELIVERY, to = OrderStatusEnum.SIGNED)
    public void onSigned(OrderTransitionDTO payload) {
        orderDomainService.signOrder(payload);
    }

    /**
     * 拒收：已发货 -> 已拒收
     */
    @OrderTransition(from = OrderStatusEnum.DELIVERY, to = OrderStatusEnum.REFUSED)
    public void onRefused(OrderTransitionDTO payload) {
        orderDomainService.refuseOrder(payload);
    }

    /**
     * 完成：已签收 -> 已完成
     */
    @OrderTransition(from = OrderStatusEnum.SIGNED, to = OrderStatusEnum.FINISH)
    public void onFinished(OrderTransitionDTO payload) {
        orderDomainService.finishOrder(payload);
    }

    /**
     * 退款（从已支付）：已支付 -> 已退费
     */
    @OrderTransition(from = OrderStatusEnum.PAID, to = OrderStatusEnum.REFUND)
    public void onRefundedFromPaid(OrderTransitionDTO payload) {
        orderDomainService.refundOrderFromPaid(payload);
    }

    /**
     * 退款（从已拒收）：已拒收 -> 已退费
     */
    @OrderTransition(from = OrderStatusEnum.REFUSED, to = OrderStatusEnum.REFUND)
    public void onRefundedFromRefused(OrderTransitionDTO payload) {
        orderDomainService.refundOrderFromRefused(payload);
    }

    /**
     * (from, to) 组合
     */
    private record TransitionKey(OrderStatusEnum from, OrderStatusEnum to) {
    }

    /**
     * 延迟加载处理器映射，避免类初始化顺序问题
     */
    private static final class HandlerHolder {

        private static final Map<TransitionKey, Method> HANDLERS = buildHandlers();

        private static Map<TransitionKey, Method> buildHandlers() {
            Map<TransitionKey, Method> handlers = new HashMap<>();
            for (Method method : OrderStateMachineListener.class.getDeclaredMethods()) {
                OrderTransition annotation = method.getAnnotation(OrderTransition.class);
                if (annotation == null) {
                    continue;
                }
                handlers.put(new TransitionKey(annotation.from(), annotation.to()), method);
            }
            log.info("[订单状态机] 已注册流转处理器: {}", handlers.keySet());
            return Collections.unmodifiableMap(handlers);
        }
    }
}
