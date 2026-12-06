package com.redshop.order.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 买家订单列表
 *
 * @author Jason Feng
 * @since 2026-12-02 17:05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindOrderListReqVO {

    /**
     * 订单状态筛选，0 或不传表示全部
     */
    private Integer orderStatus;

    /**
     * 页码，从 1 开始
     */
    @Builder.Default
    private Integer pageNo = 1;

    /**
     * 每页条数
     */
    @Builder.Default
    private Integer pageSize = 10;
}
