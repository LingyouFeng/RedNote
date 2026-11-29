package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 购物车异步落库消息
 *
 * @author Jason Feng
 * @since 2026-11-29 20:12
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartOperateMqDTO {

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 操作类型：1 覆盖写入，2 删除，3 清空
     */
    private Integer operateType;

    /**
     * SKU ID（清空时为空）
     */
    private Long skuId;

    /**
     * SPU ID（清空时为空）
     */
    private Long spuId;

    /**
     * 商家店铺 ID（清空时为空）
     */
    private Long storeId;

    /**
     * 操作后的最终数量（覆盖写，不累加）
     */
    private Integer quantity;

    /**
     * 操作时间戳（毫秒），仅用于排查乱序
     */
    private Long opTime;
}
