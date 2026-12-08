package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 订单创建事件消息（与订单模块 OrderSubmitMqDTO 的 JSON 字段对齐，只取需要的部分）
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedMqDTO {

    /**
     * 买家
     */
    private Long userId;

    /**
     * 已下单商品
     */
    private List<Item> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {

        private Long skuId;

        private Integer quantity;
    }
}
