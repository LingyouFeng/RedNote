package com.redshop.order.domain.mapper;

import com.redshop.order.domain.dataobject.OrderSubmitLogDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 下单提交流水 Mapper
 *
 * @author Jason Feng
 * @since 2026-12-02 16:52
 */
@Mapper
public interface OrderSubmitLogDOMapper {

    /**
     * 插入提交流水（trade_no 唯一，重复会抛异常，用作事务消息本地事务的幂等）
     *
     * @param record 流水
     * @return 影响行数
     */
    int insert(OrderSubmitLogDO record);

    OrderSubmitLogDO selectByTradeNo(@Param("tradeNo") String tradeNo);

    /**
     * 标记处理结果（仅处理中状态可更新）
     *
     * @param tradeNo  父单号
     * @param status   目标状态：1 成功，2 失败
     * @param errorMsg 失败原因
     * @return 影响行数
     */
    int updateStatus(@Param("tradeNo") String tradeNo,
                     @Param("status") Integer status,
                     @Param("errorMsg") String errorMsg);
}
