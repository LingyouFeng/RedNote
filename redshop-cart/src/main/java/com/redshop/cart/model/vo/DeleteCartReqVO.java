package com.redshop.cart.model.vo;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 删除购物车商品（支持批量）
 *
 * @author Jason Feng
 * @since 2026-11-29 18:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeleteCartReqVO {

    /**
     * 要删除的 SKU ID 集合
     */
    @NotEmpty(message = "待删除的商品不能为空")
    private List<Long> skuIds;
}
