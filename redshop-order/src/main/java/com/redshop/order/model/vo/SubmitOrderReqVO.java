package com.redshop.order.model.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提交订单
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitOrderReqVO {

    @NotEmpty(message = "结算页快照 ID 不能为空")
    private String checkoutSnapshotId;

    @NotEmpty(message = "结算页凭证不能为空")
    private String checkoutToken;

    @NotBlank(message = "requestId 不能为空")
    private String requestId;
}
