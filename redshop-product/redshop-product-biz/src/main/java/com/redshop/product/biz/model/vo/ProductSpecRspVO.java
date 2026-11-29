package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品规格维度，如「颜色」「尺码」
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSpecRspVO {

    /**
     * 属性 ID
     */
    private Long attrId;

    /**
     * 规格名称，如「颜色」
     */
    private String attrName;

    /**
     * 该规格的可选值
     */
    private List<ProductSpecValueRspVO> values;
}
