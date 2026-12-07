package com.redshop.order.model.dto;

import com.redshop.order.model.vo.OrderDetailRspVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单详情缓存内容
 * <p>
 * 存进 Redis Hash 的 info 字段，带上 buyerId 用于缓存命中时的归属校验。
 *
 * @author Jason Feng
 * @since 2026-12-07 21:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCacheDTO {

    /**
     * 买家 ID（归属校验）
     */
    private Long buyerId;

    /**
     * 订单详情
     */
    private OrderDetailRspVO detail;
}
