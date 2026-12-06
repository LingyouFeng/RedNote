package com.redshop.order.model.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 结算页预览
 *
 * @author Jason Feng
 * @since 2026-12-04 15:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutReqVO {

    /**
     * 选中的商品（购物车勾选项）
     */
    @NotEmpty(message = "结算商品不能为空")
    @Valid
    private List<CheckoutItemVO> items;

    /**
     * 结算商品项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CheckoutItemVO {

        @NotNull(message = "商品 SKU ID 不能为空")
        private Long skuId;

        @NotNull(message = "商家 STORE ID 不能为空")
        private Long storeId;

        @NotNull(message = "购买数量不能为空")
        @Min(value = 1, message = "购买数量不能小于 1")
        private Integer quantity;
    }
}
