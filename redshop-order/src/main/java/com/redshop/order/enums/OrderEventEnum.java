package com.redshop.order.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单事件（状态机的事件）
 *
 * @author Jason Feng
 * @since 2026-12-04 15:30
 */
@Getter
@AllArgsConstructor
public enum OrderEventEnum {

    // 支付
    PAY("pay", "支付订单"),
    // 发货
    DELIVER("deliver", "订单发货"),
    // 签收
    SIGN("sign", "订单签收"),
    // 拒收
    REFUSE("refuse", "订单拒收"),
    // 买家取消
    CANCEL("cancel", "取消订单"),
    // 超时未支付关闭
    TIMEOUT("timeout", "超时关闭"),
    // 完成
    FINISH("finish", "订单完成"),
    // 退款
    REFUND("refund", "订单退款"),
    ;

    private final String code;
    private final String desc;
}
