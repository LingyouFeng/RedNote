package com.redshop.order.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import com.redshop.order.service.OrderCacheService;
import com.redshop.order.service.OrderCreator;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * 订单创建事件事务消息的本地事务
 * <p>
 * 本地事务 = 建单。建单成功才 COMMIT，消息才会投递给下游；
 * 重复执行（MQ 重投 / 事务回查）时，订单已存在直接 COMMIT，保证事件不丢。
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@Slf4j
@Component
@RocketMQTransactionListener(rocketMQTemplateBeanName = "orderCreatedRocketMQTemplate")
public class OrderCreatedTransactionListener implements RocketMQLocalTransactionListener {

    @Resource
    private OrderCreator orderCreator;

    @Resource
    private OrderCacheService orderCacheService;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        OrderSubmitMqDTO mqDTO = arg instanceof OrderSubmitMqDTO dto ? dto : parsePayload(msg);
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo())) {
            log.error("==> 【订单创建事务消息】消息体为空，回滚");
            return RocketMQLocalTransactionState.ROLLBACK;
        }

        try {
            List<TradeOrderDO> created = transactionTemplate.execute(status -> orderCreator.create(mqDTO));
            // 事务已提交，增量刷新列表索引，保证新订单立刻可见
            orderCacheService.cacheCreatedOrders(mqDTO.getUserId(), created);
            return RocketMQLocalTransactionState.COMMIT;
        } catch (DuplicateKeyException e) {
            // 订单已存在说明上次已建成功：必须 COMMIT，否则事件永远发不出去
            List<TradeOrderDO> existed = orderCreator.findByTradeNo(mqDTO.getTradeNo());
            if (existed.isEmpty()) {
                log.warn("==> 【订单创建事务消息】重复建单但查不到订单，回滚, tradeNo: {}", mqDTO.getTradeNo());
                return RocketMQLocalTransactionState.ROLLBACK;
            }
            orderCacheService.cacheCreatedOrders(mqDTO.getUserId(), existed);
            log.warn("==> 【订单创建事务消息】重复建单，按已存在处理, tradeNo: {}, 订单数: {}",
                    mqDTO.getTradeNo(), existed.size());
            return RocketMQLocalTransactionState.COMMIT;
        } catch (Exception e) {
            log.error("==> 【订单创建事务消息】建单失败，回滚, tradeNo: {}", mqDTO.getTradeNo(), e);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }

    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        OrderSubmitMqDTO mqDTO = parsePayload(msg);
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo())) {
            return RocketMQLocalTransactionState.ROLLBACK;
        }
        return orderCreator.exists(mqDTO.getTradeNo())
                ? RocketMQLocalTransactionState.COMMIT
                : RocketMQLocalTransactionState.ROLLBACK;
    }

    private OrderSubmitMqDTO parsePayload(Message msg) {
        try {
            Object payload = msg.getPayload();
            String body = payload instanceof byte[] bytes
                    ? new String(bytes, StandardCharsets.UTF_8)
                    : String.valueOf(payload);
            return JSON.parseObject(body, OrderSubmitMqDTO.class);
        } catch (Exception e) {
            log.error("==> 【订单创建事务消息】解析消息体失败", e);
            return null;
        }
    }
}
