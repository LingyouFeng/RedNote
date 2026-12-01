package com.redshop.order.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * trade_order 表实体类
 *
 * @author Jason Feng
 * @since 2026-11-30 21:31
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderDO {

    private Long id;

    private String bizIdentifier;

    private Long orderId;

    private Long buyerId;

    private Long sellerId;

    private Integer orderStatus;

    private Integer closeType;

    private Long skuId;

    private String skuName;

    private String skuMainUrl;

    private BigDecimal skuPrice;

    private Short skuCount;

    private Long couponId;

    private String couponName;

    private BigDecimal orderAmount;

    private BigDecimal payAmount;

    private Integer payType;

    private LocalDateTime payTime;

    private String payTradeNo;

    private LocalDateTime orderConfirmedTime;

    private LocalDateTime orderFinishedTime;

    private LocalDateTime orderCloseTime;

    private Integer deleteStatus;

    private Integer lockVersion;

    private Integer snapshotVersion;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}