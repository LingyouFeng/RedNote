package com.redshop.order.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * order_submit_log 表实体类
 * <p>
 * 一次下单的提交流水，同时也作为事务消息「本地事务」的落点：
 * 事务消息回查时只要这条记录存在就提交消息。
 *
 * @author Jason Feng
 * @since 2026-12-02 16:50
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSubmitLogDO {

    private Long id;

    /**
     * 父单号
     */
    private String tradeNo;

    private Long userId;

    private Integer itemCount;

    private BigDecimal totalAmount;

    /**
     * 0 处理中，1 下单成功，2 下单失败
     */
    private Integer status;

    private String errorMsg;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
