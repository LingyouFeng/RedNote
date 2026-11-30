package com.redshop.cart.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 修改购物车商品的规格
 *
 * @author Jason Feng
 * @since 2026-11-30 10:20
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCartSkuReqVO {

    /**
     * 购物车中原来的 SKU ID
     */
    @NotNull(message = "原商品 SKU ID 不能为空")
    private Long skuId;

    /**
     * 切换后的 SKU ID（必须是同一个 SPU 下的）
     */
    @NotNull(message = "新商品 SKU ID 不能为空")
    private Long newSkuId;
}
