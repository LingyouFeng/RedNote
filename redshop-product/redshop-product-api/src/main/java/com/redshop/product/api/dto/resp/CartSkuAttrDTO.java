package com.redshop.product.api.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SKU 的单个规格取值（属性 + 属性值）
 *
 * @author Jason Feng
 * @since 2026-11-30 10:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CartSkuAttrDTO {

    /**
     * 属性 ID
     */
    private Long attrId;

    /**
     * 属性名称，如「颜色」
     */
    private String attrName;

    /**
     * 属性值 ID
     */
    private Long attrValId;

    /**
     * 属性值，如「雾霾蓝」
     */
    private String attrVal;
}
