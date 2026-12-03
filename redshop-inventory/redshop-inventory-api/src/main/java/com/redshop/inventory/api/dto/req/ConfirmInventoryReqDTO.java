package com.redshop.inventory.api.dto.req;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 确认库存（支付成功，占用转为已售）
 *
 * @author Jason Feng
 * @since 2026-12-02 16:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmInventoryReqDTO {

    /**
     * 父单号
     */
    @NotNull(message = "父单号不能为空")
    private String tradeNo;

    /**
     * 买家用户 ID
     */
    @NotNull(message = "用户 ID 不能为空")
    private Long userId;

    /**
     * 待确认的商品
     */
    @NotEmpty(message = "商品不能为空")
    private List<InventoryItemReqDTO> items;
}
