package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品参数项
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductParamRspVO {

    /**
     * 属性 ID
     */
    private Long attrId;

    /**
     * 参数名称，如「材质」
     */
    private String attrName;

    /**
     * 参数值，如「100%精梳棉」
     */
    private String value;
}
