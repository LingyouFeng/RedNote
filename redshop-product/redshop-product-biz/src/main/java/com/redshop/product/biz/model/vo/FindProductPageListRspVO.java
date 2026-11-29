package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商品推荐列表 - 商品卡片
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindProductPageListRspVO {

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

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * 商家店铺名称
     */
    private String storeName;

    /**
     * 商家店铺 logo
     */
    private String storeLogo;
}
