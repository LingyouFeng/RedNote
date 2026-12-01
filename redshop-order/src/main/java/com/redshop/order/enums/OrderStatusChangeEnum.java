package com.redshop.order.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态变更枚举
 *
 * @author Jason Feng
 * @since 2026-11-30 20:23
 */
@Getter
@AllArgsConstructor
public enum OrderStatusChangeEnum {
    /**
     * 订单已创建
     */
    ORDER_CREATED(OrderStatusEnum.NULL, OrderStatusEnum.CREATED, OrderOperateTypeEnum.NEW_ORDER, "created"),

    /**
     * 订单已确认
     */
    ORDER_CONFIRM(OrderStatusEnum.CREATED, OrderStatusEnum.CONFIRM, OrderOperateTypeEnum.PRE_PAY_ORDER, "confirm"),

    /**
     * 订单已支付
     */
    ORDER_PAID(OrderStatusEnum.CONFIRM, OrderStatusEnum.PAID, OrderOperateTypeEnum.PAID_ORDER, "paid"),

    /**
     * 订单已履约
     */
    ORDER_FULFILLED(OrderStatusEnum.PAID, OrderStatusEnum.FULFILL, OrderOperateTypeEnum.PUSH_ORDER_FULFILL, "fulfill"),

    /**
     * 订单已出库
     */
    ORDER_OUT_STOCKED(OrderStatusEnum.FULFILL, OrderStatusEnum.OUT_STOCK, OrderOperateTypeEnum.ORDER_OUT_STOCK, "out_stock"),

    /**
     * 订单已配送
     */
    ORDER_DELIVERED(OrderStatusEnum.OUT_STOCK, OrderStatusEnum.DELIVERY, OrderOperateTypeEnum.ORDER_DELIVERED, "delivery"),

    /**
     * 订单已签收
     */
    ORDER_SIGNED(OrderStatusEnum.DELIVERY, OrderStatusEnum.SIGNED, OrderOperateTypeEnum.ORDER_SIGNED, "signed"),

    /**
     * 订单已取消
     */
    ORDER_CANCEL(OrderStatusEnum.CANCELLED, OrderStatusEnum.CANCELLED, OrderOperateTypeEnum.ORDER_CANCEL, "cancel"),

    /**
     * 订单已拒收
     */
    ORDER_REFUSED(OrderStatusEnum.CREATED, OrderStatusEnum.REFUSED, OrderOperateTypeEnum.ORDER_REFUSED, "refused"),

    /**
     * 订单已超时
     */
    ORDER_TIME_OUT(OrderStatusEnum.CREATED, OrderStatusEnum.TIME_OUT, OrderOperateTypeEnum.ORDER_TIME_OUT, "time_out"),

    /**
     * 订单已完成
     */
    ORDER_FINISH(OrderStatusEnum.SIGNED, OrderStatusEnum.FINISH, OrderOperateTypeEnum.ORDER_FINISH, "finish");

    /**
     * 原状态
     */
    private final OrderStatusEnum fromStatus;

    /**
     * 目标状态
     */
    private final OrderStatusEnum toStatus;

    /**
     * 操作类型
     */
    private final OrderOperateTypeEnum operateType;

    /**
     * 标签
     */
    private final String tags;

    /**
     * 是否发送事件
     */
    private boolean sendEvent;

    /**
     * 构造函数
     *
     * @param orderStatusEnum
     * @param orderStatusEnum1
     * @param orderOperateTypeEnum
     * @param created
     */
    OrderStatusChangeEnum(OrderStatusEnum orderStatusEnum, OrderStatusEnum orderStatusEnum1, OrderOperateTypeEnum orderOperateTypeEnum, String created) {
        this.fromStatus = orderStatusEnum;
        this.toStatus = orderStatusEnum1;
        this.operateType = orderOperateTypeEnum;
        this.tags = created;
    }
}