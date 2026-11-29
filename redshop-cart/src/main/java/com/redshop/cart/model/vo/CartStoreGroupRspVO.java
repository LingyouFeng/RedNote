package com.redshop.cart.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 购物车中的店铺分组
 *
 * @author Jason Feng
 * @since 2026-11-29 18:31
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartStoreGroupRspVO {

    /**
     * 店铺 ID
     */
    private Long storeId;

    /**
     * 店铺名称
     */
    private String storeName;

    /**
     * 店铺 logo
     */
    private String storeLogo;

    /**
     * 该店铺下的购物车商品
     */
    private List<CartItemRspVO> items;
}
