package com.redshop.order.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 订单商品
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemRspVO {

    private Long skuId;

    private Long spuId;

    private String skuName;

    private String skuImage;

    private String specText;

    private BigDecimal price;

    private Integer quantity;

    private BigDecimal amount;
}
