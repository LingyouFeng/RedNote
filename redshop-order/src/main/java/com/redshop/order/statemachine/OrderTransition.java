package com.redshop.order.statemachine;

import com.redshop.order.enums.OrderStatusEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 订单状态流转处理器标记
 * <p>
 * from / to 的类型直接是 {@link OrderStatusEnum}，不用写 "CREATED"、"PAID" 这类字符串；
 * 监听器第一次使用时扫描这些方法，建立 (from, to) -> 方法 的映射，流转发生时按映射调用。
 *
 * @author Jason Feng
 * @since 2026-12-08 19:40
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OrderTransition {

    /**
     * 源状态
     */
    OrderStatusEnum from();

    /**
     * 目标状态
     */
    OrderStatusEnum to();
}
