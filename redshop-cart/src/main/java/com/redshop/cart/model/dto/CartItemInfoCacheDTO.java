package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 购物车商品信息缓存（Redis Hash cart:{userId}:info 的 value）
 * <p>
 * 只放「基本不变」的商品快照，数量与规格分别存在 qty / attr 两个 Hash 里。
 *
 * @author Jason Feng
 * @since 2026-11-30 10:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemInfoCacheDTO {

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * 商品标题（快照，商品服务不可用时兜底展示）
     */
    private String title;

    /**
     * 商品图片（快照）
     */
    private String image;

    /**
     * 规格文案，如：颜色:雾霾蓝 / 尺码:M
     */
    private String specText;

    /**
     * 加购时价格（快照，展示时优先取实时价格）
     */
    private BigDecimal price;

    /**
     * SKU 状态快照
     */
    private Integer skuStatus;

    /**
     * SPU 状态快照
     */
    private Integer spuStatus;
}
