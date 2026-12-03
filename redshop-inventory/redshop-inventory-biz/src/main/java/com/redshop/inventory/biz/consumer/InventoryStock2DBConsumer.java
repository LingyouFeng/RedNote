package com.redshop.inventory.biz.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.inventory.biz.constant.MQConstants;
import com.redshop.inventory.biz.constant.RedisKeyConstants;
import com.redshop.inventory.biz.domain.dataobject.InventoryOperateLogDO;
import com.redshop.inventory.biz.domain.mapper.InventoryDOMapper;
import com.redshop.inventory.biz.domain.mapper.InventoryOperateLogDOMapper;
import com.redshop.inventory.biz.enums.InventoryOperateTypeEnum;
import com.redshop.inventory.biz.model.dto.InventoryStock2DbMqDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 库存变动异步落库
 * <p>
 * 幂等策略：以 (bizNo, skuId, bizType) 为唯一键先落流水，
 * 流水已是终态（成功/失败）的直接跳过；流水处于“处理中”的继续执行，
 * 因此 MQ 重试不会重复扣减。
 *
 * @author Jason Feng
 * @since 2026-12-02 16:25
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_INVENTORY_STOCK_2_DB,
        topic = MQConstants.TOPIC_INVENTORY_STOCK_2_DB)
public class InventoryStock2DBConsumer implements RocketMQListener<String> {

    @Resource
    private InventoryDOMapper inventoryDOMapper;
    @Resource
    private InventoryOperateLogDOMapper inventoryOperateLogDOMapper;
    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public void onMessage(String body) {
        log.info("## 消费到了 MQ 【库存落库】, {}...", body);

        InventoryStock2DbMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, InventoryStock2DbMqDTO.class);
        } catch (Exception e) {
            log.error("## 解析库存落库消息失败，丢弃, body: {}", body, e);
            return;
        }

        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getBizType())
                || CollUtil.isEmpty(mqDTO.getItems())) {
            log.warn("## 库存落库消息缺少必要字段，丢弃: {}", body);
            return;
        }

        for (InventoryItemReqDTO item : mqDTO.getItems()) {
            applyOne(mqDTO.getBizType(), mqDTO.getBizNo(), item);
        }
    }

    private void applyOne(Integer bizType, String bizNo, InventoryItemReqDTO item) {
        Long skuId = item.getSkuId();
        Integer quantity = item.getQuantity();

        InventoryOperateLogDO operateLog = inventoryOperateLogDOMapper.selectByUnique(bizNo, skuId, bizType);
        if (Objects.isNull(operateLog)) {
            InventoryOperateLogDO newLog = InventoryOperateLogDO.builder()
                    .bizType(bizType)
                    .bizNo(bizNo)
                    .skuId(skuId)
                    .quantity(quantity)
                    .beforeStock(0)
                    .afterStock(0)
                    .status(0)
                    .remark("")
                    .build();
            int inserted = inventoryOperateLogDOMapper.insertIgnore(newLog);
            operateLog = inserted == 1 ? newLog
                    : inventoryOperateLogDOMapper.selectByUnique(bizNo, skuId, bizType);
        }

        if (Objects.isNull(operateLog)) {
            throw new IllegalStateException("库存流水落库失败, bizNo=" + bizNo + ", skuId=" + skuId);
        }
        // 已是终态，说明这条消息处理过了
        if (!Objects.equals(0, operateLog.getStatus())) {
            log.info("## 库存流水已处理，跳过, bizNo: {}, skuId: {}, bizType: {}", bizNo, skuId, bizType);
            return;
        }

        int rows = applyStockChange(bizType, skuId, operateLog.getQuantity());
        if (rows > 0) {
            inventoryOperateLogDOMapper.updateStatus(operateLog.getId(), 1, "OK");
            log.info("## 库存落库成功, bizNo: {}, skuId: {}, bizType: {}, quantity: {}",
                    bizNo, skuId, bizType, operateLog.getQuantity());
            // 已售数量变了，同步刷新商品详情页的缓存
            refreshSoldCache(bizType, skuId, operateLog.getQuantity());
        } else {
            // 库存不足属于业务终态，不重试；记录失败原因供对账
            inventoryOperateLogDOMapper.updateStatus(operateLog.getId(), 2, "库存不足，落库失败");
            log.error("## 库存落库失败（库存不足）, bizNo: {}, skuId: {}, bizType: {}, quantity: {}",
                    bizNo, skuId, bizType, operateLog.getQuantity());
        }
    }

    /**
     * 同步商品详情页的「已售数量」缓存
     * <p>
     * 只有支付确认（+n）和退款（-n）会改变已售数量。
     * 缓存存在时直接 INCRBY，避免删缓存后热点 SKU 瞬时回源；
     * 缓存不存在则跳过，下次查询会从 DB 重建。
     *
     * @param bizType  操作类型
     * @param skuId    SKU ID
     * @param quantity 变动数量
     */
    private void refreshSoldCache(Integer bizType, Long skuId, Integer quantity) {
        InventoryOperateTypeEnum typeEnum = InventoryOperateTypeEnum.getOperateType(bizType);
        int delta;
        if (typeEnum == InventoryOperateTypeEnum.CONFIRM) {
            delta = quantity;
        } else if (typeEnum == InventoryOperateTypeEnum.REFUND_ROLLBACK) {
            delta = -quantity;
        } else {
            // 预扣 / 取消回滚 / 超时回滚不影响已售数量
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

    private int applyStockChange(Integer bizType, Long skuId, Integer quantity) {
        InventoryOperateTypeEnum typeEnum = InventoryOperateTypeEnum.getOperateType(bizType);
        if (Objects.isNull(typeEnum)) {
            log.warn("## 未知的库存操作类型: {}", bizType);
            return 0;
        }
        return switch (typeEnum) {
            case PREDEDUCT -> inventoryDOMapper.deductStock(skuId, quantity);
            case CONFIRM -> inventoryDOMapper.confirmStock(skuId, quantity);
            case CANCEL_ROLLBACK, TIMEOUT_ROLLBACK -> inventoryDOMapper.rollbackStock(skuId, quantity);
            case REFUND_ROLLBACK -> inventoryDOMapper.refundStock(skuId, quantity);
            default -> 0;
        };
    }
}
