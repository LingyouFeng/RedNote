package com.redshop.order.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单操作类型枚举
 *
 * @author Jason Feng
 * @since 2026-11-30 20:24
 */
@Getter
@AllArgsConstructor
public enum OrderOperateTypeEnum {

    NEW_ORDER(1, "订单已创建"),
    PRE_PAY_ORDER(2, "订单已确认"),
    PAID_ORDER(3, "订单已支付"),
    PUSH_ORDER_FULFILL(4, "订单已履约"),
    ORDER_OUT_STOCK(5, "订单已出库"),
    ORDER_DELIVERED(6, "订单已配送"),
    ORDER_SIGNED(9, "订单已签收"),
    ORDER_CANCEL(8, "订单已取消"),
    ORDER_REFUSED(9, "订单已拒收"),
    ORDER_TIME_OUT(10, "订单已超时"),
    ORDER_FINISH(11, "订单已完成"),
    ORDER_REFUND(12, "订单已退款");

    private final Integer code;
    private final String msg;

    OrderOperateTypeEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
