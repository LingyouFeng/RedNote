package com.redshop.inventory.api.dto.req;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 回滚库存（取消 / 超时 / 退款）
 *
 * @author Jason Feng
 * @since 2026-12-02 16:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RollbackInventoryReqDTO {

    /**
     * 父单号
     */
    @NotNull(message = "父单号不能为空")
    private String tradeNo;

    /**
     * 买家用户 ID
     */
    @NotNull(message = "用户 ID 不能为空")
    private Long userId;

    /**
     * 操作类型，仅允许回滚类：
     * 3 取消回滚（占用 -> 可售）、4 超时回滚（占用 -> 可售）、5 退款回滚（已售 -> 可售）。
     * <p>
     * 1 下单预扣、2 支付确认属于正向操作，分别走 /inventory/api/v1/prededuct、/inventory/api/v1/confirm，不在此接口传。
     */
    @NotNull(message = "操作类型不能为空")
    private Integer bizType;

    /**
     * 待回滚的商品
     */
    @NotEmpty(message = "商品不能为空")
    private List<InventoryItemReqDTO> items;
}
