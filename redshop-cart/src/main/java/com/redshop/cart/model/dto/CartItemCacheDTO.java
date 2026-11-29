package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 购物车缓存项（Redis ZSet 的 member），商品信息与数量放在一起
 *
 * @author Jason Feng
 * @since 2026-11-29 20:12
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemCacheDTO {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * 购买数量
     */
    private Integer quantity;

    /**
     * 加入购物车时间（毫秒时间戳），同时作为 ZSet 的 score
     */
    private Long addTime;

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
