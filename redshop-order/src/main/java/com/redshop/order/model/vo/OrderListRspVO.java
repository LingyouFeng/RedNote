package com.redshop.order.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 买家订单列表项
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderListRspVO {

    private Long orderId;

    private String tradeNo;

    private Long storeId;

    private String storeName;

    private Integer orderStatus;

    private Integer itemCount;

    private BigDecimal payAmount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 订单商品（列表页只展示前几个）
     */
    private List<OrderItemRspVO> items;
}
