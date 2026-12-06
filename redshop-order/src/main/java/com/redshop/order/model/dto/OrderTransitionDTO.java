package com.redshop.order.model.dto;

import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 订单状态流转的上下文数据
 * <p>
 * 通过状态机消息头传递，Action 里按需取用，
 * 避免把业务参数塞进枚举或散落在各个方法签名里。
 *
 * @author Jason Feng
 * @since 2026-12-04 17:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderTransitionDTO {

    /**
     * 消息头 key
     */
    public static final String HEADER = "orderTransitionPayload";

    /**
     * 买家
     */
    private Long userId;

    /**
     * 父单号
     */
    private String tradeNo;

    /**
     * 订单号
     */
    private Long orderId;

    /**
     * skuId 及 相应数量
     */
    List<InventoryItemReqDTO> items;

    /**
     * 支付方式（支付事件使用）
     */
    private Integer payType;

    /**
     * 支付流水号（支付事件使用）
     */
    private String payTradeNo;

    /**
     * 操作人（买家 / 商家 / 系统）
     */
    private Long operatorId;

    /**
     * 备注（取消原因等）
     */
    private String remark;
}
