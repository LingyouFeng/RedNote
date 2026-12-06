package com.redshop.order.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 支付订单（模拟支付）
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayOrderReqVO {

    @NotNull(message = "订单号不能为空")
    private Long orderId;

    /**
     * 支付方式：1 余额，2 支付宝，3 微信
     */
    private Integer payType;
}
