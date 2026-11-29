package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品规格维度及其可选值（销售属性），非表实体，仅用于详情页聚合查询结果映射
 *
 * @author Jason Feng
 * @since 2026-11-29 15:32
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSpecDO {

    /**
     * 属性 ID（规格维度，如颜色、尺码）
     */
    private Long attrId;

    /**
     * 属性名称
     */
    private String attrName;

    /**
     * 属性值 ID（规格可选值）
     */
    private Long attrValId;

    /**
     * 属性值
     */
    private String attrVal;
}
