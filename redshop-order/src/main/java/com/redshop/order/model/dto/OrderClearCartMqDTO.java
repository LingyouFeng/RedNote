package com.redshop.order.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 清理购物车消息（与购物车模块 ClearCartMqDTO 字段保持一致，跨服务消息契约不共享类）
 *
 * @author Jason Feng
 * @since 2026-12-02 17:00
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderClearCartMqDTO {

    private Long userId;

    private List<Long> skuIds;
}
