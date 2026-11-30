package com.redshop.cart.mq;

import com.alibaba.fastjson.JSON;
import com.redshop.cart.constant.MQConstants;
import com.redshop.cart.domain.mapper.CartDOMapper;
import com.redshop.cart.enums.CartOperateTypeEnum;
import com.redshop.cart.model.dto.CartOperateMqDTO;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 购物车落库消息生产者
 * <p>
 * 所有写操作都是「先写 Redis（快速返回） -> 再异步发 MQ 落库」，发送链路的可靠性按三级递进：
 * <ol>
 *     <li>发送失败：应用层重试 {@link #MAX_SEND_RETRY} 次（线性退避）</li>
 *     <li>重试耗尽：转为直接落库兜底（覆盖写幂等，即使「实际发送成功但回调超时」导致两条路径各写一次，DB 结果也一致）</li>
 *     <li>兜底也失败：数据暂时只存在于 Redis，记录 ERROR 日志等待告警/对账修复</li>
 * </ol>
 *
 * @author Jason Feng
 * @since 2026-11-29 20:20
 */
@Slf4j
@Component
public class CartMqProducer {

    /**
     * 发送最大尝试次数（含首次）
     */
    private static final int MAX_SEND_RETRY = 3;

    /**
     * 重试基础退避（毫秒），实际退避 = 次数 × 该值，线性递增
     */
    private static final long RETRY_BACKOFF_BASE_MS = 200;

    @Resource
    private RocketMQTemplate rocketMQTemplate;
    @Resource
    private CartDOMapper cartDOMapper;

    /**
     * 重试调度器：RocketMQ 的回调在其内部线程池执行，不能在其中 sleep 阻塞其他消息的回调，
     * 因此重试统一丢到这个单线程调度器里延迟执行
     */
    private final ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "cart-mq-retry");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 发送购物车操作消息
     *
     * @param operateMqDTO 操作消息
     */
    public void send(CartOperateMqDTO operateMqDTO) {
        doSend(operateMqDTO, 1);
    }

    /**
     * 第 attempt 次尝试发送，失败后延迟重试，耗尽后兜底落库
     */
    private void doSend(CartOperateMqDTO operateMqDTO, int attempt) {
        String payload = JSON.toJSONString(operateMqDTO);
        try {
            Message<String> message = MessageBuilder.withPayload(payload).build();
            rocketMQTemplate.asyncSend(MQConstants.TOPIC_CART_OPERATE_2_DB, message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    if (attempt > 1) {
                        log.info("==> 【购物车落库】第 {} 次重试发送成功, payload: {}", attempt, payload);
                    }
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("==> 【购物车落库】第 {}/{} 次发送失败, payload: {}",
                            attempt, MAX_SEND_RETRY, payload, throwable);
                    retryOrFallback(operateMqDTO, attempt, throwable);
                }
            });
        } catch (Exception e) {
            // 同步异常（如 broker 不可达立即失败、producer 已关闭）与回调异常走同一套重试
            log.error("==> 【购物车落库】第 {}/{} 次发送抛出异常, payload: {}",
                    attempt, MAX_SEND_RETRY, payload, e);
            retryOrFallback(operateMqDTO, attempt, e);
        }
    }

    /**
     * 失败后的分流：还有次数则延迟重试，否则直接落库兜底
     */
    private void retryOrFallback(CartOperateMqDTO operateMqDTO, int attempt, Throwable cause) {
        if (attempt < MAX_SEND_RETRY) {
            long backoffMs = RETRY_BACKOFF_BASE_MS * attempt;
            log.info("==> 【购物车落库】{}ms 后进行第 {} 次重试, payload: {}",
                    backoffMs, attempt + 1, JSON.toJSONString(operateMqDTO));
            retryScheduler.schedule(() -> doSend(operateMqDTO, attempt + 1), backoffMs, TimeUnit.MILLISECONDS);
            return;
        }
        fallbackToDb(operateMqDTO, cause);
    }

    /**
     * 重试耗尽后的兜底：绕过 MQ 直接落库（与 Cart2DBConsumer 的消费逻辑一致）。
     * 覆盖写语义天然幂等，即使 MQ 消息其实发送成功、后续又消费了一次，DB 结果也不受影响。
     */
    private void fallbackToDb(CartOperateMqDTO operateMqDTO, Throwable cause) {
        log.error("==> 【购物车落库】重试 {} 次全部失败, 转为直接落库兜底, payload: {}",
                MAX_SEND_RETRY, JSON.toJSONString(operateMqDTO), cause);
        try {
            persistDirect(operateMqDTO);
            log.info("==> 【购物车落库】直接落库兜底成功, payload: {}", JSON.toJSONString(operateMqDTO));
        } catch (Exception e) {
            // 兜底也失败：数据只存在于 Redis 中（Redis 为准），记录 ERROR 等待告警/对账任务修复
            log.error("==> 【购物车落库】直接落库兜底也失败, 数据暂时仅存在于 Redis, payload: {}",
                    JSON.toJSONString(operateMqDTO), e);
        }
    }

    /**
     * 直接落库：最终数量覆盖，与 Cart2DBConsumer 的语义保持一致
     */
    private void persistDirect(CartOperateMqDTO dto) {
        if (CartOperateTypeEnum.UPSERT.getCode().equals(dto.getOperateType())) {
            if (Objects.isNull(dto.getSkuId()) || Objects.isNull(dto.getQuantity())) {
                log.warn("==> 【购物车落库】兜底 UPSERT 消息缺少 skuId/quantity, 丢弃: {}", JSON.toJSONString(dto));
                return;
            }
            cartDOMapper.upsertQuantity(dto.getUserId(),
                    Objects.isNull(dto.getStoreId()) ? 0L : dto.getStoreId(),
                    Objects.isNull(dto.getSpuId()) ? 0L : dto.getSpuId(),
                    dto.getSkuId(),
                    dto.getQuantity());
        } else if (CartOperateTypeEnum.DELETE.getCode().equals(dto.getOperateType())) {
            if (Objects.isNull(dto.getSkuId())) {
                log.warn("==> 【购物车落库】兜底 DELETE 消息缺少 skuId, 丢弃: {}", JSON.toJSONString(dto));
                return;
            }
            cartDOMapper.deleteByUserIdAndSkuIds(dto.getUserId(), Collections.singletonList(dto.getSkuId()));
        } else if (CartOperateTypeEnum.CLEAR.getCode().equals(dto.getOperateType())) {
            cartDOMapper.deleteAllByUserId(dto.getUserId());
        } else {
            log.warn("==> 【购物车落库】兜底消息操作类型未知: {}", JSON.toJSONString(dto));
        }
    }

    @PreDestroy
    public void shutdown() {
        retryScheduler.shutdown();
    }
}
