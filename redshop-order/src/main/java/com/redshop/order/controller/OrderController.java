package com.redshop.order.controller;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.order.model.vo.*;
import com.redshop.order.service.OrderService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 订单接口
 *
 * @author Jason Feng
 * @since 2026-12-02 17:35
 */
@Slf4j
@RestController
@RequestMapping("/order/api/v1")
public class OrderController {

    @Resource
    private OrderService orderService;

    /**
     * 结算页预览
     */
    @PostMapping("/checkout")
    public Result<CheckoutRspVO> checkout(@RequestBody @Valid CheckoutReqVO reqVO) {
        return orderService.checkout(reqVO);
    }

    /**
     * 提交订单
     */
    @PostMapping("/submit")
    public Result<SubmitOrderRspVO> submitOrder(@RequestBody @Valid SubmitOrderReqVO reqVO) {
        return orderService.submitOrder(reqVO);
    }

    /**
     * 查询下单结果（异步建单，前端轮询）
     */
    @GetMapping("/submit/result")
    public Result<SubmitOrderResultRspVO> getSubmitResult(@RequestParam("tradeNo") String tradeNo) {
        return orderService.getSubmitResult(tradeNo);
    }

    /**
     * 支付订单
     */
    @PostMapping("/pay")
    public Result<?> payOrder(@RequestBody @Valid PayOrderReqVO reqVO) {
        return orderService.payOrder(reqVO);
    }

    /**
     * 取消订单
     */
    @PostMapping("/cancel")
    public Result<?> cancelOrder(@RequestBody @Valid CancelOrderReqVO reqVO) {
        return orderService.cancelOrder(reqVO);
    }

    /**
     * 买家订单列表
     */
    @GetMapping("/list")
    public PageResult<?> findOrderList(@Valid FindOrderListReqVO reqVO) {
        return orderService.findOrderList(reqVO);
    }

    /**
     * 订单详情
     */
    @GetMapping("/detail")
    public Result<OrderDetailRspVO> findOrderDetail(@Valid FindOrderDetailReqVO reqVO) {
        return orderService.findOrderDetail(reqVO);
    }
}
