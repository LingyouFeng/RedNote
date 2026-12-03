package com.redshop.inventory.biz.model.dto;

import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 库存变动落库消息
 *
 * @author Jason Feng
 * @since 2026-12-02 16:20
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryStock2DbMqDTO {

    /**
     * 操作类型，见 {@link com.redshop.inventory.biz.enums.InventoryOperateTypeEnum}
     */
    private Integer bizType;

    /**
     * 业务单号（父单号）
     */
    private String bizNo;

    /**
     * 变动的商品
     */
    private List<InventoryItemReqDTO> items;
}
