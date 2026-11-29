package com.redshop.store.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商家店铺下的商品卡片
 *
 * @author Jason Feng
 * @since 2026-11-29 17:48
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindStoreProductRspVO {

    /**
     * 商品 SPU ID
     */
    private Long spuId;

    /**
     * 商品标题
     */
    private String title;

    /**
     * 商品主图
     */
    private String mainImage;

    /**
     * 最低售价
     */
    private BigDecimal price;

    /**
     * 最高售价，与最低价相同表示只有一个价格
     */
    private BigDecimal maxPrice;
}
