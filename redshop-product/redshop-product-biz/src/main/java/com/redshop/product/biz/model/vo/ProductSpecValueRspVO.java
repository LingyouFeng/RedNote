package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品规格可选值
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSpecValueRspVO {

    /**
     * 属性值 ID
     */
    private Long attrValId;

    /**
     * 属性值，如「雾霾蓝」
     */
    private String value;
}
