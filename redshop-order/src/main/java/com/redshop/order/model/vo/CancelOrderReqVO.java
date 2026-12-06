package com.redshop.order.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 取消订单
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelOrderReqVO {

    @NotNull(message = "订单号不能为空")
    private Long orderId;

    /**
     * 取消原因
     */
    private String reason;
}
