package com.redshop.order.service;

import com.rednote.common.exception.BusinessException;
import com.redshop.inventory.api.dto.mq.InventoryChangeMqDTO;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.enums.InventoryOperateTypeEnum;
import com.redshop.order.enums.OrderResultCodeEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.mq.OrderInventoryMqProducer;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 订单领域服务，被状态机监听器回调
 * <p>
 * 涉及库存的流转（支付 / 取消 / 超时 / 退款）发「库存变更事务消息」：本地事务负责订单状态落库，成功后消息投递给库存服务。
 *
 * @author Jason Feng
 * @since 2026-12-05 21:25
 */
@Slf4j
@Component
public class OrderDomainService {

    @Resource
    private TradeOrderDOMapper tradeOrderDOMapper;
    @Resource
    private OrderInventoryMqProducer orderInventoryMqProducer;
    @Resource
    private OrderCacheService orderCacheService;

    /**
     * 支付：待付款 -> 待发货，同时通知库存确认（占用转已售）
     */
    public void payOrder(OrderTransitionDTO transitionDTO) {
        orderInventoryMqProducer.sendInventoryChange(
                buildInventoryChange(transitionDTO, InventoryOperateTypeEnum.CONFIRM.getCode(),
                        OrderStatusEnum.CREATED.getCode(), OrderStatusEnum.PAID.getCode()),
                MQConstants.TAG_INVENTORY_PAID);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.CREATED.getCode(), OrderStatusEnum.PAID.getCode());
        log.info("用户支付订单，订单状态与库存变更消息已提交, orderId: {}", transitionDTO.getOrderId());
    }

    /**
     * 取消：待付款 -> 已取消，同时通知库存回滚（占用转可售）
     */
    public void cancelOrder(OrderTransitionDTO transitionDTO) {
        orderInventoryMqProducer.sendInventoryChange(
                buildInventoryChange(transitionDTO, InventoryOperateTypeEnum.CANCEL_ROLLBACK.getCode(),
                        OrderStatusEnum.CREATED.getCode(), OrderStatusEnum.CANCELLED.getCode()),
                MQConstants.TAG_INVENTORY_CANCELLED);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.CREATED.getCode(), OrderStatusEnum.CANCELLED.getCode());
        log.info("用户取消订单，订单状态与库存变更消息已提交, orderId: {}, reason: {}",
                transitionDTO.getOrderId(), transitionDTO.getRemark());
    }

    /**
     * 超时：待付款 -> 已超时，同时通知库存回滚（占用转可售）
     */
    public void timeoutOrder(OrderTransitionDTO transitionDTO) {
        orderInventoryMqProducer.sendInventoryChange(
                buildInventoryChange(transitionDTO, InventoryOperateTypeEnum.TIMEOUT_ROLLBACK.getCode(),
                        OrderStatusEnum.CREATED.getCode(), OrderStatusEnum.TIME_OUT.getCode()),
                MQConstants.TAG_INVENTORY_TIME_OUT);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.CREATED.getCode(), OrderStatusEnum.TIME_OUT.getCode());
        log.info("超时关闭订单，订单状态与库存变更消息已提交, orderId: {}", transitionDTO.getOrderId());
    }

    /**
     * 退款（从已支付）：已支付 -> 已退费，同时通知库存退款回滚（已售转可售）
     */
    public void refundOrderFromPaid(OrderTransitionDTO transitionDTO) {
        orderInventoryMqProducer.sendInventoryChange(
                buildInventoryChange(transitionDTO, InventoryOperateTypeEnum.REFUND_ROLLBACK.getCode(),
                        OrderStatusEnum.PAID.getCode(), OrderStatusEnum.REFUND.getCode()),
                MQConstants.TAG_INVENTORY_REFUND);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.PAID.getCode(), OrderStatusEnum.REFUND.getCode());
        log.info("订单退款，订单状态与库存变更消息已提交, orderId: {}", transitionDTO.getOrderId());
    }

    /**
     * 退款（从已拒收）：已拒收 -> 已退费，同时通知库存退款回滚（已售转可售）
     */
    public void refundOrderFromRefused(OrderTransitionDTO transitionDTO) {
        orderInventoryMqProducer.sendInventoryChange(
                buildInventoryChange(transitionDTO, InventoryOperateTypeEnum.REFUND_ROLLBACK.getCode(),
                        OrderStatusEnum.REFUSED.getCode(), OrderStatusEnum.REFUND.getCode()),
                MQConstants.TAG_INVENTORY_REFUND);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.REFUSED.getCode(), OrderStatusEnum.REFUND.getCode());
        log.info("订单拒收后退款，订单状态与库存变更消息已提交, orderId: {}", transitionDTO.getOrderId());
    }

    /**
     * 发货：待发货 -> 已发货（无库存变更）
     */
    public void deliverOrder(OrderTransitionDTO transitionDTO) {
        casUpdateStatus(transitionDTO.getOrderId(), OrderStatusEnum.PAID, OrderStatusEnum.DELIVERY);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.PAID.getCode(), OrderStatusEnum.DELIVERY.getCode());
    }

    /**
     * 签收：已发货 -> 已签收（无库存变更）
     */
    public void signOrder(OrderTransitionDTO transitionDTO) {
        casUpdateStatus(transitionDTO.getOrderId(), OrderStatusEnum.DELIVERY, OrderStatusEnum.SIGNED);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.DELIVERY.getCode(), OrderStatusEnum.SIGNED.getCode());
    }

    /**
     * 拒收：已发货 -> 已拒收（无库存变更）
     */
    public void refuseOrder(OrderTransitionDTO transitionDTO) {
        casUpdateStatus(transitionDTO.getOrderId(), OrderStatusEnum.DELIVERY, OrderStatusEnum.REFUSED);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.DELIVERY.getCode(), OrderStatusEnum.REFUSED.getCode());
    }

    /**
     * 完成：已签收 -> 已完成（无库存变更）
     */
    public void finishOrder(OrderTransitionDTO transitionDTO) {
        casUpdateStatus(transitionDTO.getOrderId(), OrderStatusEnum.SIGNED, OrderStatusEnum.FINISH);
        orderCacheService.updateOrderStatus(transitionDTO.getUserId(), transitionDTO.getOrderId(),
                OrderStatusEnum.SIGNED.getCode(), OrderStatusEnum.FINISH.getCode());
    }

    /**
     * 构建库存变更消息
     */
    private InventoryChangeMqDTO buildInventoryChange(OrderTransitionDTO transitionDTO, Integer operateType,
                                                      Integer fromStatus, Integer toStatus) {
        return InventoryChangeMqDTO.builder()
                .orderId(transitionDTO.getOrderId())
                .tradeNo(transitionDTO.getTradeNo())
                .userId(transitionDTO.getUserId())
                .operateType(operateType)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .payType(transitionDTO.getPayType())
                .payTradeNo(transitionDTO.getPayTradeNo())
                .remark(transitionDTO.getRemark())
                .items(transitionDTO.getItems())
                .build();
    }

    /**
     * 只改订单状态的流转（无库存变更）
     */
    private void casUpdateStatus(Long orderId, OrderStatusEnum fromStatus, OrderStatusEnum toStatus) {
        int rows = tradeOrderDOMapper.casUpdateStatus(orderId, fromStatus.getCode(), toStatus.getCode());
        if (rows == 0) {
            throw new BusinessException(OrderResultCodeEnum.ORDER_STATUS_ILLEGAL);
        }
        log.info("订单状态流转落库成功, orderId: {}, {} -> {}", orderId, fromStatus, toStatus);
    }
}
