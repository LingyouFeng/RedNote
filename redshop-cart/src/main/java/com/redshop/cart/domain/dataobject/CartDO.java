package com.redshop.cart.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * cart表实体类
 *
 * @author Jason Feng
 * @since 2026-11-29 18:25
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartDO {

    private Long id;

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * 商品 SPU ID
     */
    private Long spuId;

    /**
     * 商品 SKU ID
     */
    private Long skuId;

    /**
     * 购买数量
     */
    private Integer quantity;

    /**
     * 软删除：0 未删除，1 删除
     */
    private Boolean isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
