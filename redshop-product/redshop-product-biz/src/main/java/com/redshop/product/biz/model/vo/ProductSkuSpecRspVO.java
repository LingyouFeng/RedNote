package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SKU 的单个规格取值
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSkuSpecRspVO {

    /**
     * 属性 ID
     */
    private Long attrId;

    /**
     * 规格名称，如「颜色」
     */
    private String attrName;

    /**
     * 属性值 ID
     */
    private Long attrValId;

    /**
     * 属性值，如「雾霾蓝」
     */
    private String value;
}
