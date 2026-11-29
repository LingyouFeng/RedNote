package com.redshop.cart.model.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 修改购物车商品数量
 *
 * @author Jason Feng
 * @since 2026-11-29 18:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCartQuantityReqVO {

    /**
     * SKU ID
     */
    @NotNull(message = "商品 SKU ID 不能为空")
    private Long skuId;

    /**
     * 新的购买数量
     */
    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量不能小于 1")
    @Max(value = 99, message = "单个商品最多购买 99 件")
    private Integer quantity;
}
