package com.redshop.order.domain.mapper;

import com.redshop.order.domain.dataobject.TradeOrderItemDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单明细 Mapper
 *
 * @author Jason Feng
 * @since 2026-12-02 16:52
 */
@Mapper
public interface TradeOrderItemDOMapper {

    /**
     * 批量插入订单明细
     *
     * @param records 明细
     * @return 影响行数
     */
    int batchInsert(@Param("records") List<TradeOrderItemDO> records);

    /**
     * 查询多个订单的明细
     *
     * @param orderIds 订单号集合
     * @return 明细
     */
    List<TradeOrderItemDO> selectByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 查询单个订单的明细
     *
     * @param orderId 订单号
     * @return 明细
     */
    List<TradeOrderItemDO> selectByOrderId(@Param("orderId") Long orderId);
}
