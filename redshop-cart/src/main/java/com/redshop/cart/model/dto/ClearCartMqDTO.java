package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 下单成功后清理购物车消息
 *
 * @author Jason Feng
 * @since 2026-12-02 16:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClearCartMqDTO {

    /**
     * 买家用户 ID
     */
    private Long userId;

    /**
     * 已下单的 SKU 集合
     */
    private List<Long> skuIds;
}
