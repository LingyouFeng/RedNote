package com.redshop.order.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.mq.InventoryChangeMqDTO;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.enums.InventoryOperateTypeEnum;
import com.redshop.order.enums.OrderCloseTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * 库存变更事务消息的本地事务监听器
 * <p>
 * 本地事务 = 订单状态落库。落库成功返回 COMMIT，库存变更消息才会投递给库存服务；
 * 落库失败（状态已被并发修改）返回 ROLLBACK，消息不会投递。
 *
 * @author Jason Feng
 * @since 2026-12-07 09:38
 */
@Slf4j
@Component
@RocketMQTransactionListener(rocketMQTemplateBeanName = "inventoryRocketMQTemplate")
public class OrderInventoryTransactionListener implements RocketMQLocalTransactionListener {

    @Resource
    private TradeOrderDOMapper tradeOrderDOMapper;

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        InventoryChangeMqDTO mqDTO = arg instanceof InventoryChangeMqDTO dto ? dto : parsePayload(msg);
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getOrderId())) {
            log.error("==> 【库存事务消息】消息体为空，回滚");
            return RocketMQLocalTransactionState.ROLLBACK;
        }

        InventoryOperateTypeEnum operateType = InventoryOperateTypeEnum.getOperateType(mqDTO.getOperateType());
        if (Objects.isNull(operateType)) {
            log.error("==> 【库存事务消息】未知的库存操作类型, operateType: {}", mqDTO.getOperateType());
            return RocketMQLocalTransactionState.ROLLBACK;
        }

        try {
            // 本地事务：订单状态落库（CAS，只能从 fromStatus 流转到 toStatus）
            int rows = switch (operateType) {
                case CONFIRM -> tradeOrderDOMapper.payOrder(mqDTO.getOrderId(), mqDTO.getFromStatus(),
                        mqDTO.getToStatus(), mqDTO.getPayType(), mqDTO.getPayTradeNo());
                case CANCEL_ROLLBACK -> tradeOrderDOMapper.closeOrder(mqDTO.getOrderId(), mqDTO.getFromStatus(),
                        mqDTO.getToStatus(), OrderCloseTypeEnum.BUYER_CANCEL.getCode());
                case TIMEOUT_ROLLBACK -> tradeOrderDOMapper.closeOrder(mqDTO.getOrderId(), mqDTO.getFromStatus(),
                        mqDTO.getToStatus(), OrderCloseTypeEnum.TIMEOUT.getCode());
                case REFUND_ROLLBACK -> tradeOrderDOMapper.casUpdateStatus(mqDTO.getOrderId(),
                        mqDTO.getFromStatus(), mqDTO.getToStatus());
                default -> 0;
            };
            if (rows == 0) {
                log.warn("==> 【库存事务消息】订单状态已变更，本地事务回滚, orderId: {}", mqDTO.getOrderId());
                return RocketMQLocalTransactionState.ROLLBACK;
            }
            log.info("==> 【库存事务消息】订单状态落库成功, orderId: {}, {} -> {}",
                    mqDTO.getOrderId(), mqDTO.getFromStatus(), mqDTO.getToStatus());
            return RocketMQLocalTransactionState.COMMIT;
        } catch (Exception e) {
            log.error("==> 【库存事务消息】订单状态落库异常，回滚, orderId: {}", mqDTO.getOrderId(), e);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }

    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        InventoryChangeMqDTO mqDTO = parsePayload(msg);
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getOrderId())) {
            return RocketMQLocalTransactionState.ROLLBACK;
        }
        TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(mqDTO.getOrderId());
        if (Objects.isNull(order)) {
            return RocketMQLocalTransactionState.ROLLBACK;
        }
        // 状态已经不是原状态，说明本地事务执行过，提交消息；否则回滚
        return Objects.equals(order.getOrderStatus(), mqDTO.getFromStatus())
                ? RocketMQLocalTransactionState.ROLLBACK
                : RocketMQLocalTransactionState.COMMIT;
    }

    private InventoryChangeMqDTO parsePayload(Message msg) {
        try {
            Object payload = msg.getPayload();
            String body = payload instanceof byte[] bytes
                    ? new String(bytes, StandardCharsets.UTF_8)
                    : String.valueOf(payload);
            return JSON.parseObject(body, InventoryChangeMqDTO.class);
        } catch (Exception e) {
            log.error("==> 【库存事务消息】解析消息体失败", e);
            return null;
        }
    }
}
