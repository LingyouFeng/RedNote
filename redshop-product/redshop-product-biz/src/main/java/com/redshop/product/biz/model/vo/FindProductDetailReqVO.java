package com.redshop.product.biz.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询商品详情
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindProductDetailReqVO {

    /**
     * 商品 SPU ID
     */
    @NotNull(message = "商品 ID 不能为空")
    private Long spuId;
}
