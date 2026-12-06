package com.redshop.order.service;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.order.model.vo.*;

/**
 * 订单服务
 *
 * @author Jason Feng
 * @since 2026-11-30 21:39
 */
public interface OrderService {

    /**
     * 结算页预览
     *
     * @param reqVO 选中的商品
     * @return 结算页数据
     */
    Result<CheckoutRspVO> checkout(CheckoutReqVO reqVO);

    /**
     * 提交订单
     *
     * @param reqVO 下单请求
     * @return 父单号，前端据此轮询下单结果
     */
    Result<SubmitOrderRspVO> submitOrder(SubmitOrderReqVO reqVO);

    /**
     * 查询下单结果（异步建单，前端轮询）
     *
     * @param tradeNo 父单号
     * @return 下单状态 + 拆单结果
     */
    Result<SubmitOrderResultRspVO> getSubmitResult(String tradeNo);

    /**
     * 支付订单（模拟支付）
     *
     * @param reqVO 订单号 + 支付方式
     * @return 响应结果
     */
    Result<?> payOrder(PayOrderReqVO reqVO);

    /**
     * 取消订单（回滚库存）
     *
     * @param reqVO 订单号
     * @return 响应结果
     */
    Result<?> cancelOrder(CancelOrderReqVO reqVO);

    /**
     * 买家订单列表
     *
     * @param reqVO 状态 + 分页
     * @return 分页订单
     */
    PageResult<?> findOrderList(FindOrderListReqVO reqVO);

    /**
     * 订单详情
     *
     * @param reqVO 订单号
     * @return 订单详情
     */
    Result<OrderDetailRspVO> findOrderDetail(FindOrderDetailReqVO reqVO);
}
