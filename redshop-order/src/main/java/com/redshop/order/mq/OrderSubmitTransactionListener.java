package com.redshop.order.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.order.domain.dataobject.OrderSubmitLogDO;
import com.redshop.order.domain.mapper.OrderSubmitLogDOMapper;
import com.redshop.order.enums.OrderSubmitStatusEnum;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * 下单事务消息监听器
 * <p>
 * 本地事务只做一件事：把下单请求写进 order_submit_log（trade_no 唯一）。
 * 只要这条记录在，消息就提交；消费者据此建单，重复消费也能被唯一键挡住。
 *
 * @author Jason Feng
 * @since 2026-12-02 17:22
 */
@Slf4j
@Component
@RocketMQTransactionListener
public class OrderSubmitTransactionListener implements RocketMQLocalTransactionListener {

    @Resource
    private OrderSubmitLogDOMapper orderSubmitLogDOMapper;

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        try {
            OrderSubmitMqDTO mqDTO = arg instanceof OrderSubmitMqDTO
                    ? (OrderSubmitMqDTO) arg : parsePayload(msg);
            if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo())) {
                log.error("==> 【事务消息】下单消息体为空，回滚");
                return RocketMQLocalTransactionState.ROLLBACK;
            }

            OrderSubmitLogDO submitLog = OrderSubmitLogDO.builder()
                    .tradeNo(mqDTO.getTradeNo())
                    .userId(mqDTO.getUserId())
                    .itemCount(mqDTO.getItemCount())
                    .totalAmount(mqDTO.getTotalAmount())
                    .status(OrderSubmitStatusEnum.PROCESSING.getCode())
                    .errorMsg("")
                    .build();
            try {
                orderSubmitLogDOMapper.insert(submitLog);
            } catch (DuplicateKeyException e) {
                // trade_no 唯一：重复提交视为已存在，直接提交消息
                log.warn("==> 【事务消息】下单流水已存在，直接提交, tradeNo: {}", mqDTO.getTradeNo());
            }
            return RocketMQLocalTransactionState.COMMIT;
        } catch (Exception e) {
            log.error("==> 【事务消息】本地事务执行失败，回滚消息", e);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }

    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        OrderSubmitMqDTO mqDTO = parsePayload(msg);
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo())) {
            return RocketMQLocalTransactionState.ROLLBACK;
        }
        OrderSubmitLogDO submitLog = orderSubmitLogDOMapper.selectByTradeNo(mqDTO.getTradeNo());
        if (Objects.isNull(submitLog)) {
            log.warn("==> 【事务消息】回查：下单流水不存在，回滚, tradeNo: {}", mqDTO.getTradeNo());
            return RocketMQLocalTransactionState.ROLLBACK;
        }
        return RocketMQLocalTransactionState.COMMIT;
    }

    private OrderSubmitMqDTO parsePayload(Message msg) {
        try {
            Object payload = msg.getPayload();
            String body = payload instanceof byte[]
                    ? new String((byte[]) payload, StandardCharsets.UTF_8)
                    : String.valueOf(payload);
            return JSON.parseObject(body, OrderSubmitMqDTO.class);
        } catch (Exception e) {
            log.error("==> 【事务消息】解析消息体失败", e);
            return null;
        }
    }
}
