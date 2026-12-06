package com.redshop.order.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单关闭类型
 *
 * @author Jason Feng
 * @since 2026-12-02 16:55
 */
@Getter
@AllArgsConstructor
public enum OrderCloseTypeEnum {

    // 买家主动取消
    BUYER_CANCEL(1, "买家取消"),
    // 超时未支付
    TIMEOUT(2, "超时未支付"),
    // 退款关闭
    REFUND(3, "退款关闭"),
    ;

    private final Integer code;
    private final String msg;
}
