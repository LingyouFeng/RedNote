package com.redshop.inventory.api.dto.mq;

import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 订单状态流转后触发的库存变更消息（事务消息）
 * <p>
 * 订单服务在「订单状态落库」的本地事务成功后投递，库存服务消费后执行实际的库存变更。
 *
 * @author Jason Feng
 * @since 2026-12-07 09:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryChangeMqDTO {

    /**
     * 订单号
     */
    private Long orderId;

    /**
     * 父单号
     */
    private String tradeNo;

    /**
     * 买家
     */
    private Long userId;

    /**
     * 库存操作类型，见 InventoryOperateTypeEnum：2 确认，3 取消回滚，4 超时回滚，5 退款回滚
     */
    private Integer operateType;

    /**
     * 订单原状态（用于状态机/CAS 校验）
     */
    private Integer fromStatus;

    /**
     * 订单目标状态
     */
    private Integer toStatus;

    /**
     * 支付方式
     */
    private Integer payType;

    /**
     * 支付流水号
     */
    private String payTradeNo;

    /**
     * 备注
     */
    private String remark;

    /**
     * 变更的 SKU 及数量
     */
    private List<InventoryItemReqDTO> items;
}
