package com.redshop.order.config;

import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.statemachine.OrderStateMachineListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.config.EnableStateMachine;
import org.springframework.statemachine.config.EnumStateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;

import java.util.EnumSet;

/**
 * 订单状态机配置
 * <p>
 * 这里只声明「状态 + 事件」的流转规则，不写任何业务逻辑；
 * 流转发生后做什么由 {@link OrderStateMachineListener} 的 @OnTransition 方法处理。
 * 新增流转时：这里加一行配置 + 监听器加一个方法，互不耦合。
 *
 * <pre>
 * CREATED  --pay------> PAID
 * CREATED  --cancel---> CANCELLED
 * CREATED  --timeout--> TIME_OUT
 *
 * PAID     --deliver--> DELIVERY
 * PAID     --refund---> REFUND
 *
 * DELIVERY --sign-----> SIGNED
 * DELIVERY --refuse---> REFUSED
 * SIGNED   --finish---> FINISH
 * REFUSED  --refund---> REFUND
 * </pre>
 *
 * @author Jason Feng
 * @since 2026-12-04 15:30
 */
@Configuration
@EnableStateMachine(name = "orderStateMachine")
public class OrderStateMachineConfig extends EnumStateMachineConfigurerAdapter<OrderStatusEnum, OrderEventEnum> {

    @Override
    public void configure(StateMachineStateConfigurer<OrderStatusEnum, OrderEventEnum> states) throws Exception {
        states.withStates()
                .initial(OrderStatusEnum.CREATED)
                .states(EnumSet.allOf(OrderStatusEnum.class));
    }

    @Override
    public void configure(StateMachineTransitionConfigurer<OrderStatusEnum, OrderEventEnum> transitions) throws Exception {
        transitions
                // 待付款 -> 待发货
                .withExternal().source(OrderStatusEnum.CREATED).target(OrderStatusEnum.PAID)
                .event(OrderEventEnum.PAY)
                .and()
                // 待付款 -> 已取消
                .withExternal().source(OrderStatusEnum.CREATED).target(OrderStatusEnum.CANCELLED)
                .event(OrderEventEnum.CANCEL)
                .and()
                // 待付款 -> 已超时
                .withExternal().source(OrderStatusEnum.CREATED).target(OrderStatusEnum.TIME_OUT)
                .event(OrderEventEnum.TIMEOUT)
                .and()
                // 待发货 -> 已发货
                .withExternal().source(OrderStatusEnum.PAID).target(OrderStatusEnum.DELIVERY)
                .event(OrderEventEnum.DELIVER)
                .and()
                // 待发货 -> 已退费
                .withExternal().source(OrderStatusEnum.PAID).target(OrderStatusEnum.REFUND)
                .event(OrderEventEnum.REFUND)
                .and()
                // 已发货 -> 已签收
                .withExternal().source(OrderStatusEnum.DELIVERY).target(OrderStatusEnum.SIGNED)
                .event(OrderEventEnum.SIGN)
                .and()
                // 已发货 -> 已拒收
                .withExternal().source(OrderStatusEnum.DELIVERY).target(OrderStatusEnum.REFUSED)
                .event(OrderEventEnum.REFUSE)
                .and()
                // 已签收 -> 已完成
                .withExternal().source(OrderStatusEnum.SIGNED).target(OrderStatusEnum.FINISH)
                .event(OrderEventEnum.FINISH)
                .and()
                // 已拒收 -> 已退费
                .withExternal().source(OrderStatusEnum.REFUSED).target(OrderStatusEnum.REFUND)
                .event(OrderEventEnum.REFUND);
    }
}
