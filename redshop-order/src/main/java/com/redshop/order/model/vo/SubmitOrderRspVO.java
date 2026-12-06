package com.redshop.order.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提交订单响应
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitOrderRspVO {

    /**
     * 父单号，前端用它轮询下单结果
     */
    private String tradeNo;

    /**
     * 下单状态：0 处理中（异步建单，正常会立刻返回 0）
     */
    private Integer status;
}
