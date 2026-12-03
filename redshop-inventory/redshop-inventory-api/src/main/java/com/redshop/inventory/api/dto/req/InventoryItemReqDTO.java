package com.redshop.inventory.api.dto.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 库存操作的商品项
 *
 * @author Jason Feng
 * @since 2026-12-02 16:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryItemReqDTO {

    /**
     * SKU ID
     */
    @NotNull(message = "SKU ID 不能为空")
    private Long skuId;

    /**
     * 数量
     */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量不能小于 1")
    private Integer quantity;
}
