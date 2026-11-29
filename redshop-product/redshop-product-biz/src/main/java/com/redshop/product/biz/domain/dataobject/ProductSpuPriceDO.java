package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商品价格区间（按 SPU 聚合 SKU 得到），非表实体，仅用于聚合查询结果映射
 *
 * @author Jason Feng
 * @since 2026-11-29 15:32
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSpuPriceDO {

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 最低售价
     */
    private BigDecimal minPrice;

    /**
     * 最高售价
     */
    private BigDecimal maxPrice;
}
