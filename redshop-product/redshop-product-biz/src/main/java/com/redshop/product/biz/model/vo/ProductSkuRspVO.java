package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品 SKU
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSkuRspVO {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * SKU 编码
     */
    private String skuCode;

    /**
     * 售价
     */
    private BigDecimal price;

    /**
     * SKU 图片
     */
    private String image;

    /**
     * 重量（kg）
     */
    private BigDecimal weight;

    /**
     * 状态：2 已上架，4 已售罄
     */
    private Integer status;

    /**
     * 该 SKU 的规格组合，如 颜色:雾霾蓝、尺码:M
     */
    private List<ProductSkuSpecRspVO> specs;
}
