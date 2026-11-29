package com.redshop.product.api.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商家店铺下的商品卡片
 *
 * @author Jason Feng
 * @since 2026-11-29 17:44
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindStoreProductItemRspDTO {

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
     * 最高售价
     */
    private BigDecimal maxPrice;
}
