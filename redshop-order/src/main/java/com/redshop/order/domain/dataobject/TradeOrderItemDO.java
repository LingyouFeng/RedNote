package com.redshop.order.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * trade_order_item 表实体类（订单商品快照）
 *
 * @author Jason Feng
 * @since 2026-12-02 16:50
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderItemDO {

    private Long id;

    private Long orderId;

    private String tradeNo;

    private Long spuId;

    private Long skuId;

    private String skuName;

    private String skuImage;

    private String specText;

    private BigDecimal price;

    private Integer quantity;

    private BigDecimal amount;

    private LocalDateTime createTime;
}
