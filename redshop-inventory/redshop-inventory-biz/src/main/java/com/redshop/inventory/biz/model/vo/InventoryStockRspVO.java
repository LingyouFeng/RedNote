package com.redshop.inventory.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 可售数量、已售数量与余量状态（商品详情页展示）
 *
 * @author Jason Feng
 * @since 2026-12-03 15:00
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryStockRspVO {

    /**
     * 可售数量
     */
    private Integer availableStock;

    /**
     * 已售数量
     */
    private Integer soldStock;

    /**
     * 余量状态：1 充足，2 即将售罄，3 已售罄
     */
    private Integer stockStatus;

    /**
     * 余量状态描述
     */
    private String stockStatusDesc;
}
