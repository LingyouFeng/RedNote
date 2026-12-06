package com.redshop.order.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 下单提交流水状态
 *
 * @author Jason Feng
 * @since 2026-12-02 16:55
 */
@Getter
@AllArgsConstructor
public enum OrderSubmitStatusEnum {

    // 已提交，等待 MQ 消费建单
    PROCESSING(0, "处理中"),
    // 下单成功
    SUCCESS(1, "下单成功"),
    // 下单失败
    FAIL(2, "下单失败"),
    ;

    private final Integer code;
    private final String msg;
}
