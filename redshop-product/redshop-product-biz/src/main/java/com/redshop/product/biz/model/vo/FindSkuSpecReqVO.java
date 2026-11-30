package com.redshop.product.biz.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询 SKU 的规格矩阵（商品详情页 / 购物车点属性标签弹规格页）
 *
 * @author Jason Feng
 * @since 2026-11-30 10:35
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindSkuSpecReqVO {

    /**
     * SKU ID
     */
    @NotNull(message = "商品 SKU ID 不能为空")
    private Long skuId;
}
