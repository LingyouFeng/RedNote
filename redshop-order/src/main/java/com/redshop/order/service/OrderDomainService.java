package com.redshop.order.service;

import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.Result;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.enums.InventoryOperateTypeEnum;
import com.redshop.order.enums.OrderCloseTypeEnum;
import com.redshop.order.enums.OrderResultCodeEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.rpc.InventoryRpcService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 *
 * @author Jason Feng
 * @since 2026-12-05 21:25
 */
@Slf4j
@Component
public class OrderDomainService {

    // SQL
    @Resource
    private TradeOrderDOMapper tradeOrderDOMapper;

    // RPC
    @Resource
    private InventoryRpcService inventoryRpcService;


    /**
     * 支付订单实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void payOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        String tradeNo = transitionDTO.getPayTradeNo();

        try {
            tradeOrderDOMapper.payOrder(orderId,
                    OrderStatusEnum.CREATED.getCode(),
                    OrderStatusEnum.PAID.getCode(),
                    transitionDTO.getPayType(), tradeNo);
        } catch (Exception ex) {
            log.error("用户支付订单，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("用户支付订单，订单状态流转落库成功");

        Result<?> result = inventoryRpcService.confirm(tradeNo, transitionDTO.getUserId(), transitionDTO.getItems());
        if (Objects.isNull(result) || !result.isSuccess()) {
            log.error("==> 订单支付状态流转后，确认库存失败, tradeNo: {}, message: {}",
                    tradeNo, Objects.isNull(result) ? "库存服务无响应" : result.getMessage());
            // 库存服务调用失败
            throw new BusinessException(OrderResultCodeEnum.INVENTORY_ROLLBACK_FAIL);
        }
    }

    /**
     * 取消订单实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void cancelOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.closeOrder(orderId,
                    OrderStatusEnum.CREATED.getCode(),
                    OrderStatusEnum.CANCELLED.getCode(),
                    OrderCloseTypeEnum.BUYER_CANCEL.getCode());
        } catch (Exception ex) {
            log.error("用户取消订单，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("用户取消订单，订单状态流转落库成功");

        rollbackInventory(transitionDTO, InventoryOperateTypeEnum.CANCEL_ROLLBACK);
        log.info("用户订单取消完成, orderId: {}, reason: {}", orderId, transitionDTO.getRemark());
    }

    /**
     * 超时关闭订单实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void timeoutOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.closeOrder(orderId,
                    OrderStatusEnum.CREATED.getCode(),
                    OrderStatusEnum.TIME_OUT.getCode(),
                    OrderCloseTypeEnum.TIMEOUT.getCode());
        } catch (Exception ex) {
            log.error("超时关闭订单，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("超时关闭订单，订单状态流转落库成功");

        rollbackInventory(transitionDTO, InventoryOperateTypeEnum.TIMEOUT_ROLLBACK);
        log.info("超时关闭订单完成, orderId: {}", orderId);
    }

    private void rollbackInventory(OrderTransitionDTO transitionDTO, InventoryOperateTypeEnum operateTypeEnum) {
        Result<?> result = inventoryRpcService.rollback(
                transitionDTO.getPayTradeNo(),
                transitionDTO.getUserId(),
                operateTypeEnum.getCode(),
                transitionDTO.getItems());

        if (Objects.isNull(result) || !result.isSuccess()) {
            log.error("==> 下单失败后回滚库存失败, tradeNo: {}, message: {}",
                    transitionDTO.getTradeNo(), Objects.isNull(result) ? "库存服务无响应" : result.getMessage());
            // 库存服务调用失败
            throw new BusinessException(OrderResultCodeEnum.INVENTORY_ROLLBACK_FAIL);
        }
    }

    /**
     * 订单发货实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void deliverOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.casUpdateStatus(
                    orderId,
                    OrderStatusEnum.PAID.getCode(),
                    OrderStatusEnum.DELIVERY.getCode());
        } catch (Exception ex) {
            log.error("订单发货，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("订单发货，订单状态流转落库成功");
    }

    /**
     * 订单签收实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void signOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.casUpdateStatus(
                    orderId,
                    OrderStatusEnum.DELIVERY.getCode(),
                    OrderStatusEnum.SIGNED.getCode());
        } catch (Exception ex) {
            log.error("订单签收，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("订单签收，订单状态流转落库成功");
    }

    /**
     * 订单拒收实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void refuseOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.casUpdateStatus(
                    orderId,
                    OrderStatusEnum.DELIVERY.getCode(),
                    OrderStatusEnum.REFUSED.getCode());
        } catch (Exception ex) {
            log.error("订单拒收，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("订单拒收，订单状态流转落库成功");
    }

    /**
     * 订单完成实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void finishOrder(OrderTransitionDTO transitionDTO) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.casUpdateStatus(
                    orderId,
                    OrderStatusEnum.DELIVERY.getCode(),
                    OrderStatusEnum.FINISH.getCode());
        } catch (Exception ex) {
            log.error("订单完成，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("订单完成，订单状态流转落库成功");
    }

    /**
     * 订单支付->退款 实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void refundOrderFromPaid(OrderTransitionDTO transitionDTO) {
        refund(transitionDTO, OrderStatusEnum.PAID);
    }

    /**
     * 订单拒收->退款 实际执行逻辑，被状态机回调
     *
     * @param transitionDTO 状态机上下文
     */
    public void refundOrderFromRefused(OrderTransitionDTO transitionDTO) {
        refund(transitionDTO, OrderStatusEnum.REFUSED);
    }

    private void refund(OrderTransitionDTO transitionDTO, OrderStatusEnum fromStatus) {
        Long orderId = transitionDTO.getOrderId();
        try {
            tradeOrderDOMapper.casUpdateStatus(
                    orderId,
                    fromStatus.getCode(),
                    OrderStatusEnum.REFUND.getCode());
        } catch (Exception ex) {
            log.error("订单退款，订单状态流转落库失败！", ex);
            throw ex;
        }
        log.info("订单退款，订单状态流转落库成功");

        rollbackInventory(transitionDTO, InventoryOperateTypeEnum.REFUND_ROLLBACK);
    }
}
