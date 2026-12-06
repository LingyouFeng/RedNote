package com.redshop.inventory.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * inventory_operate_log 表实体类
 *
 * @author Jason Feng
 * @since 2026-12-02 16:20
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryOperateLogDO {

    private Long id;

    /**
     * 操作类型：1 预扣，2 确认，3 取消回滚，4 超时回滚，5 退款回滚
     */
    private Integer bizType;

    /**
     * 业务单号（父单号）
     */
    private String bizNo;

    private Long skuId;

    private Integer quantity;

    private Integer beforeStock;

    private Integer afterStock;

    /**
     * 处理状态：0 处理中，1 成功，2 失败
     */
    private Integer status;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
