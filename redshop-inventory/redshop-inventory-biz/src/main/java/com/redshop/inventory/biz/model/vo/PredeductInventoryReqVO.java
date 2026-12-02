package com.redshop.inventory.biz.model.vo;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 预扣减库存
 *
 * @author Jason Feng
 * @since 2026-12-02 08:18
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredeductInventoryReqVO {

    @NotNull(message = "商品 skuId 不能为空")
    Long skuId;

    @Min(1)
    @NotNull
    Integer quantity;
}
