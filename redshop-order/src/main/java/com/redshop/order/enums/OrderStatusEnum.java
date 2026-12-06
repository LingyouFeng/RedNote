package com.redshop.order.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态枚举
 *
 * @author Jason Feng
 * @since 2026-11-30 20:19
 */
@Getter
@AllArgsConstructor
public enum OrderStatusEnum {

    CREATED(1, "已创建"),
    PAID(2, "已支付"),
    DELIVERY(3, "已发货"),
    SIGNED(4, "已签收"),
    CANCELLED(5, "已取消"),
    REFUSED(6, "已拒收"),
    TIME_OUT(7, "已超时"),
    FINISH(8, "已完成"),
    REFUND(9, "已退费"),
    ;

    private final Integer code;

    private final String msg;

    OrderStatusEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static OrderStatusEnum fromCode(Integer orderStatus) {
        if (orderStatus == null) {
            return null;
        }
        for (OrderStatusEnum orderStatusEnum : OrderStatusEnum.values()) {
            if (orderStatusEnum.getCode().equals(orderStatus)) {
                return orderStatusEnum;
            }
        }
        return null;
    }
}
