package com.redshop.cart.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 购物车商品项
 *
 * @author Jason Feng
 * @since 2026-11-29 18:31
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRspVO {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 商品标题
     */
    private String title;

    /**
     * 商品图片
     */
    private String image;

    /**
     * 规格文案，如：颜色:雾霾蓝 / 尺码:M
     */
    private String specText;

    /**
     * 当前售价
     */
    private BigDecimal price;

    /**
     * 购买数量
     */
    private Integer quantity;

    /**
     * 小计金额（price * quantity），失效商品为 null
     */
    private BigDecimal amount;

    /**
     * SKU 状态：0 草稿，1 待上架，2 已上架，3 已下架，4 已售罄
     */
    private Integer status;

    /**
     * 是否已失效（商品被删除或已下架）
     */
    private Boolean invalid;
}
