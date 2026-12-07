package com.redshop.order.domain.mapper;

import com.redshop.order.domain.dataobject.TradeOrderDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单 Mapper
 *
 * @author Jason Feng
 * @since 2026-12-02 16:52
 */
@Mapper
public interface TradeOrderDOMapper {

    int insert(TradeOrderDO record);

    TradeOrderDO selectByOrderId(@Param("orderId") Long orderId);

    List<TradeOrderDO> selectByTradeNo(@Param("tradeNo") String tradeNo);

    List<TradeOrderDO> selectByBuyer(@Param("buyerId") Long buyerId,
                                     @Param("orderStatus") Integer orderStatus,
                                     @Param("offset") long offset,
                                     @Param("pageSize") long pageSize);

    long countByBuyer(@Param("buyerId") Long buyerId, @Param("orderStatus") Integer orderStatus);

    /**
     * 支付：CAS 更新状态（只能从 已创建/已确认 流转到 已支付）
     *
     * @return 1 成功，0 状态已变更
     */
    /**
     * 支付：CAS 更新状态（源状态由状态机提供）
     *
     * @return 1 成功，0 状态已变更
     */
    int payOrder(@Param("orderId") Long orderId,
                 @Param("fromStatus") Integer fromStatus,
                 @Param("targetStatus") Integer targetStatus,
                 @Param("payType") Integer payType,
                 @Param("payTradeNo") String payTradeNo);

    /**
     * 关闭订单：CAS 更新状态（源状态由状态机提供）
     *
     * @return 1 成功，0 状态已变更
     */
    int closeOrder(@Param("orderId") Long orderId,
                   @Param("fromStatus") Integer fromStatus,
                   @Param("targetStatus") Integer targetStatus,
                   @Param("closeType") Integer closeType);

    /**
     * 通用状态流转：从源状态 CAS 到目标状态
     *
     * @param orderId    订单号
     * @param fromStatus 源状态
     * @param toStatus   目标状态
     * @return 1 成功，0 状态已变更
     */
    int casUpdateStatus(@Param("orderId") Long orderId,
                        @Param("fromStatus") Integer fromStatus,
                        @Param("toStatus") Integer toStatus);

    /**
     * 查询用户全部订单（只取订单号、状态、创建时间，用于重建列表缓存索引）
     *
     * @param buyerId 买家
     * @return 订单列表
     */
    List<TradeOrderDO> selectAllByBuyer(@Param("buyerId") Long buyerId);

    /**
     * 按订单号批量查询（列表缓存未命中时批量回源）
     *
     * @param orderIds 订单号
     * @return 订单列表
     */
    List<TradeOrderDO> selectByOrderIds(@Param("orderIds") List<Long> orderIds);
}
