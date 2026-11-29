package com.redshop.cart.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车列表（按店铺分组）
 *
 * @author Jason Feng
 * @since 2026-11-29 18:31
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindCartRspVO {

    /**
     * 按店铺分组的购物车数据
     */
    private List<CartStoreGroupRspVO> stores;

    /**
     * 商品件数合计
     */
    private Integer totalQuantity;

    /**
     * 有效商品金额合计
     */
    private BigDecimal totalPrice;
}
