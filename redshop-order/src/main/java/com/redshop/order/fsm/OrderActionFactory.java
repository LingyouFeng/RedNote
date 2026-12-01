package com.redshop.order.fsm;

import com.redshop.order.enums.OrderStatusChangeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 *
 * @author Jason Feng
 * @since 2026-11-30 20:31
 */
@Component
public class OrderActionFactory {
    /**
     *  将类型为 OrderStateAction 的 Bean 实例都注入到这里的 List 中
     */
    @Autowired
    private List<OrderStateAction<?>> actions;

    /**
     * 根据事件，获取对应的Action实例
     * @param event
     * @return
     */
    public OrderStateAction<?> getAction(OrderStatusChangeEnum event) {
        for (OrderStateAction<?> action : actions) {
            if (action == null) {
                throw new IllegalArgumentException("action 不能为空");
            }
            if (action.event() == null) {
                throw new IllegalArgumentException("event 返回值不能为空：" + action.getClass().getSimpleName());
            }

            if (action.event().equals(event)) {
                return action;
            }
        }
        return null;
    }
}
