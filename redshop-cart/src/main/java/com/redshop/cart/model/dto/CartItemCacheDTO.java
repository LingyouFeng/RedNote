package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车项（服务内部装配后的模型，分别来自 order / info / attr / qty 四个结构）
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
     * 加入购物车时间（毫秒时间戳），即 order ZSet 的 score
     */
    private Long addTime;

    /**
     * 商品标题快照
     */
    private String title;

    /**
     * 商品图片快照
     */
    private String image;

    /**
     * 规格文案，如：颜色:雾霾蓝 / 尺码:M
     */
    private String specText;

    /**
     * 加购时价格快照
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

    /**
     * 已选规格（属性 ID + 属性值 ID）
     */
    private List<CartAttrCacheDTO> attrs;
}
