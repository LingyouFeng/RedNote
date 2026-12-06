package com.redshop.order.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 下单结果查询（异步建单，前端轮询）
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitOrderResultRspVO {

    /**
     * 父单号
     */
    private String tradeNo;

    /**
     * 0 处理中，1 下单成功，2 下单失败
     */
    private Integer status;

    /**
     * 失败原因
     */
    private String errorMsg;

    /**
     * 拆单结果（按店铺）
     */
    private List<OrderBriefVO> orders;

    /**
     * 拆单后的子订单简要信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderBriefVO {

        private Long orderId;

        private Long storeId;

        private String storeName;

        private Integer orderStatus;

        private BigDecimal payAmount;
    }
}
