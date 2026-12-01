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

    NULL(0, "未知"),
    CREATED(1, "已创建"),
    CONFIRM(2, "已确认"),
    PAID(3, "已支付"),
    FULFILL(4, "已履约"),
    OUT_STOCK(5, "出库"),
    DELIVERY(6, "配送中"),
    SIGNED(7, "已签收"),
    CANCELLED(8, "已取消"),
    REFUSED(9, "已拒收"),
    TIME_OUT(10, "已超时"),
    FINISH(11, "已完成"),
    REFUND(12, "已退费"),
    INVALID(127, "无效订单");

    private final Integer code;

    private final String msg;

    OrderStatusEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static OrderStatusEnum fromCode(Integer orderStatus) {
        if (orderStatus == null) {
            return NULL;
        }
        for (OrderStatusEnum orderStatusEnum : OrderStatusEnum.values()) {
            if (orderStatusEnum.getCode().equals(orderStatus)) {
                return orderStatusEnum;
            }
        }
        return NULL;
    }
}
