package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SKU 的规格组合（每个 SKU 在每个销售属性上的取值），非表实体，仅用于详情页聚合查询结果映射
 *
 * @author Jason Feng
 * @since 2026-11-29 15:32
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSkuSpecDO {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 属性 ID
     */
    private Long attrId;

    /**
     * 属性名称
     */
    private String attrName;

    /**
     * 属性值 ID
     */
    private Long attrValId;

    /**
     * 属性值
     */
    private String attrVal;
}
