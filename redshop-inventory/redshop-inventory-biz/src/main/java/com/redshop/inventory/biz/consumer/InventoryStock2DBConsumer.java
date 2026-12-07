package com.redshop.inventory.biz.consumer;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Singleton;
import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.mq.InventoryChangeMqDTO;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.inventory.biz.constant.MQConstants;
import com.redshop.inventory.biz.constant.RedisKeyConstants;
import com.redshop.inventory.biz.domain.dataobject.InventoryOperateLogDO;
import com.redshop.inventory.biz.domain.mapper.InventoryDOMapper;
import com.redshop.inventory.biz.domain.mapper.InventoryOperateLogDOMapper;
import com.redshop.inventory.biz.enums.InventoryOperateTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 库存变更消费者（全项目唯一入口）
 * <p>
 * 消费订单服务 / 库存服务投递的库存变更消息，统一做三件事：
 * 1. 回滚类操作（取消 / 超时 / 退款）先把 Redis 分桶库存还回去；
 * 2. 更新 DB 账本（可售 / 占用 / 已售）；
 * 3. 同步商品详情页的已售数量缓存。
 * <p>
 * 幂等：以 (bizNo, skuId, bizType) 为唯一键先落流水，已终态的流水直接跳过。
 *
 * @author Jason Feng
 * @since 2026-12-02 16:25
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_INVENTORY_STOCK_2_DB,
        topic = MQConstants.TOPIC_INVENTORY_STOCK_2_DB)
public class InventoryStock2DBConsumer implements RocketMQListener<String> {

    private static final String ROLLBACK_INVENTORY_LUA = "lua/rollback_inventory.lua";

    @Value("${inventory.default.bucketNum:3}")
    private Integer defaultBucketNum;

    @Resource
    private InventoryDOMapper inventoryDOMapper;
    @Resource
    private InventoryOperateLogDOMapper inventoryOperateLogDOMapper;
    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【库存变更】, {}...", body);

        InventoryChangeMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, InventoryChangeMqDTO.class);
        } catch (Exception e) {
            log.error("## 解析库存变更消息失败，丢弃, body: {}", body, e);
            return;
        }
        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getOperateType()) || CollUtil.isEmpty(mqDTO.getItems())) {
            log.warn("## 库存变更消息缺少必要字段，丢弃: {}", body);
            return;
        }

        for (InventoryItemReqDTO item : mqDTO.getItems()) {
            applyOne(mqDTO, item);
        }
    }

    /**
     * 处理单个 SKU 的库存变更
     */
    private void applyOne(InventoryChangeMqDTO mqDTO, InventoryItemReqDTO item) {
        Integer bizType = mqDTO.getOperateType();
        String bizNo = mqDTO.getTradeNo();
        Long skuId = item.getSkuId();

        InventoryOperateLogDO operateLog = inventoryOperateLogDOMapper.selectByUnique(bizNo, skuId, bizType);
        if (Objects.isNull(operateLog)) {
            InventoryOperateLogDO newLog = InventoryOperateLogDO.builder()
                    .bizType(bizType)
                    .bizNo(bizNo)
                    .skuId(skuId)
                    .quantity(item.getQuantity())
                    .beforeStock(0)
                    .afterStock(0)
                    .status(0)
                    .remark("")
                    .build();
            int inserted = inventoryOperateLogDOMapper.insertIgnore(newLog);
            operateLog = inserted == 1 ? newLog : inventoryOperateLogDOMapper.selectByUnique(bizNo, skuId, bizType);
        }
        if (Objects.isNull(operateLog)) {
            throw new IllegalStateException("库存流水落库失败, bizNo=" + bizNo + ", skuId=" + skuId);
        }
        // 已是终态，说明这条消息处理过了
        if (!Objects.equals(0, operateLog.getStatus())) {
            log.info("## 库存流水已处理，跳过, bizNo: {}, skuId: {}, bizType: {}", bizNo, skuId, bizType);
            return;
        }

        InventoryOperateTypeEnum operateType = InventoryOperateTypeEnum.getOperateType(bizType);

        // 回滚类：先把 Redis 分桶库存还回去（流水幂等保证只还一次）
        if (operateType == InventoryOperateTypeEnum.CANCEL_ROLLBACK
                || operateType == InventoryOperateTypeEnum.TIMEOUT_ROLLBACK
                || operateType == InventoryOperateTypeEnum.REFUND_ROLLBACK) {
            restoreRedisStock(mqDTO.getUserId(), skuId, operateLog.getQuantity());
        }

        int rows = applyStockChange(operateType, skuId, operateLog.getQuantity());
        if (rows > 0) {
            inventoryOperateLogDOMapper.updateStatus(operateLog.getId(), 1, "OK");
            log.info("## 库存变更落库成功, bizNo: {}, skuId: {}, bizType: {}, quantity: {}",
                    bizNo, skuId, bizType, operateLog.getQuantity());
            // 已售数量变了，同步刷新商品详情页的缓存
            refreshSoldCache(operateType, skuId, operateLog.getQuantity());
        } else {
            // 库存不足属于业务终态，不重试；记录失败原因供对账
            inventoryOperateLogDOMapper.updateStatus(operateLog.getId(), 2, "库存不足，落库失败");
            log.error("## 库存变更落库失败（库存不足）, bizNo: {}, skuId: {}, bizType: {}, quantity: {}",
                    bizNo, skuId, bizType, operateLog.getQuantity());
        }
    }

    /**
     * 回滚类操作：归还 Redis 分桶库存（还回起始桶，与预扣时一致）
     */
    private void restoreRedisStock(Long userId, Long skuId, Integer quantity) {
        int startBucket = (int) (Math.abs(Objects.isNull(userId) ? 0L : userId) % defaultBucketNum) + 1;
        String key = RedisKeyConstants.buildInventorySkuBucketKey(skuId);
        DefaultRedisScript<Long> script = Singleton.get(ROLLBACK_INVENTORY_LUA, () -> {
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
            redisScript.setScriptSource(new ResourceScriptSource(new ClassPathResource(ROLLBACK_INVENTORY_LUA)));
            redisScript.setResultType(Long.class);
            return redisScript;
        });
        Long result = redisTemplate.execute(script, List.of(key), startBucket, quantity);
        if (result == 0L) {
            // 未预热（可能已过期/被清），库存本来就不可售，只记日志，DB 账本仍要回滚
            log.warn("## 回滚时 Redis 分桶不存在，跳过 Redis 归还, skuId: {}", skuId);
        }
    }

    /**
     * 同步商品详情页的「已售数量」缓存
     * <p>
     * 只有支付确认（+n）和退款（-n）会改变已售数量。
     */
    private void refreshSoldCache(InventoryOperateTypeEnum operateType, Long skuId, Integer quantity) {
        int delta;
        if (operateType == InventoryOperateTypeEnum.CONFIRM) {
            delta = quantity;
        } else if (operateType == InventoryOperateTypeEnum.REFUND_ROLLBACK) {
            delta = -quantity;
        } else {
            return;
        }

        String soldKey = RedisKeyConstants.buildInventorySkuSoldKey(skuId);
        try {
            if (redisTemplate.hasKey(soldKey)) {
                redisTemplate.opsForValue().increment(soldKey, delta);
                log.info("## 已售数量缓存已同步, skuId: {}, delta: {}", skuId, delta);
            }
        } catch (Exception e) {
            // 缓存值不是数字（历史格式等），删掉让下次查询重建
            redisTemplate.delete(soldKey);
            log.warn("## 已售数量缓存同步失败，已删除等待重建, skuId: {}, delta: {}", skuId, delta, e);
        }
    }

    /**
     * DB 账本变更
     */
    private int applyStockChange(InventoryOperateTypeEnum operateType, Long skuId, Integer quantity) {
        if (Objects.isNull(operateType)) {
            log.warn("## 未知的库存操作类型");
            return 0;
        }
        return switch (operateType) {
            case PREDEDUCT -> inventoryDOMapper.deductStock(skuId, quantity);
            case CONFIRM -> inventoryDOMapper.confirmStock(skuId, quantity);
            case CANCEL_ROLLBACK, TIMEOUT_ROLLBACK -> inventoryDOMapper.rollbackStock(skuId, quantity);
            case REFUND_ROLLBACK -> inventoryDOMapper.refundStock(skuId, quantity);
            default -> 0;
        };
    }
}
