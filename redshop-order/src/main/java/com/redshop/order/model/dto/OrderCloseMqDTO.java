package com.redshop.order.model.dto;

import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 超时关单消息
 *
 * @author Jason Feng
 * @since 2026-12-02 17:00
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCloseMqDTO {

    // 父单号
    private String tradeNo;

    // 买家用户 id
    private Long userId;

    // sku id 及 数量
    private List<InventoryItemReqDTO> items;
}
