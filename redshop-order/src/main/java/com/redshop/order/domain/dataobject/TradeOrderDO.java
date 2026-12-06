package com.redshop.order.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * trade_order 表实体类（按店铺拆单后的子订单）
 *
 * @author Jason Feng
 * @since 2026-12-02 16:50
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderDO {

    private Long id;

    /**
     * 子订单号
     */
    private Long orderId;

    /**
     * 父单号（一次下单）
     */
    private String tradeNo;

    private Long buyerId;

    private Long storeId;

    private String storeName;

    /**
     * 订单状态，见 OrderStatusEnum
     */
    private Integer orderStatus;

    private Integer itemCount;

    private BigDecimal totalAmount;

    private BigDecimal payAmount;

    private Integer payType;

    private LocalDateTime payTime;

    private String payTradeNo;

    private String receiverName;

    private String receiverPhone;

    private String receiverProvince;

    private String receiverCity;

    private String receiverDistrict;

    private String receiverAddress;

    private String remark;

    /**
     * 关闭类型，见 OrderCloseTypeEnum
     */
    private Integer closeType;

    /**
     * 支付超时时间
     */
    private LocalDateTime orderCloseTime;

    private LocalDateTime orderFinishTime;

    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
