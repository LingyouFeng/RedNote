package com.redshop.inventory.biz.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Singleton;
import com.rednote.common.enums.GlobalResultCodeEnum;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.Result;
import com.redshop.inventory.api.dto.req.ConfirmInventoryReqDTO;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.api.dto.req.RollbackInventoryReqDTO;
import com.redshop.inventory.biz.constant.RedisKeyConstants;
import com.redshop.inventory.biz.domain.dataobject.InventoryDO;
import com.redshop.inventory.biz.domain.mapper.InventoryDOMapper;
import com.redshop.inventory.biz.enums.InventoryOperateTypeEnum;
import com.redshop.inventory.biz.enums.InventoryResultCodeEnum;
import com.redshop.inventory.biz.enums.StockStatusEnum;
import com.redshop.inventory.biz.model.dto.InventoryStock2DbMqDTO;
import com.redshop.inventory.biz.model.vo.InventoryStockRspVO;
import com.redshop.inventory.biz.mq.InventoryMqProducer;
import com.redshop.inventory.biz.service.InventoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * 库存服务实现
 * <p>
 * 可售库存以 Redis 分桶为准（预扣/回滚都在 Redis 原子完成），
 * DB 只做账本，通过 MQ 异步落库；落库失败可由对账兜底。
 *
 * @author Jason Feng
 * @since 2026-12-01 22:24
 */
@Slf4j
@Service
public class InventoryServiceImpl implements InventoryService {

    /**
     * 「可售数量」默认的 redis key 分桶数量
     */
    @Value("${inventory.stock.default-bucket-num:3}")
    private Integer defaultBucketNum;

    /**
     * 低于该可售数量视为「即将售罄」
     */
    @Value("${inventory.stock.almost-sold-out:10}")
    private Integer almostSoldOutThreshold;

    /**
     * 已售数量缓存时长（秒），默认 60 秒
     */
    @Value("${inventory.stock.sold-cache-seconds:60}")
    private Integer soldCacheSeconds;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;
    @Resource
    private InventoryDOMapper inventoryDOMapper;
    @Resource
    private InventoryMqProducer inventoryMqProducer;

    // 预热商品 sku 库存的 lua 脚本路径
    private static final String PREHEAT_INVENTORY_LUA = "lua/preheat_inventory.lua";
    // 查询商品 sku 可售库存的 lua 脚本路径
    private static final String QUERY_INVENTORY_LUA = "lua/query_inventory.lua";
    // 预扣减商品 sku 可售库存的 lua 脚本路径
    private static final String PREDEDUCT_INVENTORY_LUA = "lua/prededuct_inventory.lua";
    // 回滚商品 sku 可售库存的 lua 脚本路径
    private static final String ROLLBACK_INVENTORY_LUA = "lua/rollback_inventory.lua";

    /**
     * 缓存过期时间随机抖动上限（秒），避免缓存击穿
     */
    private static final int SOLD_CACHE_JITTER_SECONDS = 10;


    @Override
    public Result<?> preheat(Long skuId) {
        InventoryDO inventoryDO = inventoryDOMapper.selectBySkuId(skuId);
        if (inventoryDO == null) {
            log.info("预热商品库存，库存信息不存在，skuId:{}", skuId);
            throw new BusinessException(InventoryResultCodeEnum.INVENTORY_NOT_EXIST);
        }
        if (!preheatStock(inventoryDO)) {
            throw new BusinessException(InventoryResultCodeEnum.PREHEAT_ALREADY_DONE);
        }
        return Result.success();
    }

    private boolean preheatStock(InventoryDO inventoryDO) {
        String key = RedisKeyConstants.buildInventorySkuBucketKey(inventoryDO.getSkuId());
        DefaultRedisScript<Long> script = buildLuaScript(PREHEAT_INVENTORY_LUA);
        Long result = redisTemplate.execute(script, List.of(key), defaultBucketNum, inventoryDO.getAvailableStock(),
                RedisKeyConstants.INVENTORY_SKU_BUCKET_EXPIRE_SECONDS);
        return result == 1L;
    }

    @Override
    public Result<?> query(Long skuId) {
        // 从 redis 中取可售库存
        String key = RedisKeyConstants.buildInventorySkuBucketKey(skuId);
        DefaultRedisScript<Long> script = buildLuaScript(QUERY_INVENTORY_LUA);
        Long result = redisTemplate.execute(script, List.of(key), defaultBucketNum);
        Integer availableStock = result.intValue();

        // 从 redis 中取已售库存
        String soldKey = RedisKeyConstants.buildInventorySkuSoldKey(skuId);
        Integer soldStock = (Integer) redisTemplate.opsForValue().get(soldKey);

        // 如果任意一个值从 redis 中没有取到
        if (Objects.equals(-1L, result) || Objects.isNull(soldStock)) {
            InventoryDO inventoryDO = inventoryDOMapper.selectBySkuId(skuId);
            if (Objects.isNull(inventoryDO)) {
                throw new BusinessException(InventoryResultCodeEnum.INVENTORY_NOT_EXIST);
            }
            availableStock = inventoryDO.getAvailableStock();
            soldStock = inventoryDO.getSoldStock();

            // 预热回 redis 中
            log.info("==> 可售库存缓存未命中，回源 DB 并预热, skuId: {}, availableStock: {}",
                    skuId, inventoryDO.getAvailableStock());
            preheatStock(inventoryDO);

            long ttl = soldCacheSeconds + ThreadLocalRandom.current().nextInt(SOLD_CACHE_JITTER_SECONDS);
            redisTemplate.opsForValue().set(soldKey, soldStock, ttl, TimeUnit.SECONDS);
            log.info("==> 已售数量缓存未命中，回源 DB 并刷新缓存, skuId: {}, soldStock: {}", skuId, soldStock);
        } else {
            log.debug("命中redis缓存，直接返回");
        }
        StockStatusEnum stockStatusEnum = resolveStockStatus(availableStock);
        InventoryStockRspVO rspVO = InventoryStockRspVO.builder()
                .availableStock(availableStock)
                .soldStock(soldStock)
                .stockStatus(stockStatusEnum.getCode())
                .stockStatusDesc(stockStatusEnum.getDesc())
                .build();
        return Result.success(rspVO);
    }

    /**
     * 余量状态：0 已售罄；不高于阈值 即将售罄；否则充足
     */
    private StockStatusEnum resolveStockStatus(int availableStock) {
        if (availableStock <= 0) {
            return StockStatusEnum.SOLD_OUT;
        }
        if (availableStock <= almostSoldOutThreshold) {
            return StockStatusEnum.ALMOST_SOLD_OUT;
        }
        return StockStatusEnum.SUFFICIENT;
    }

    @Override
    public Result<?> prededuct(PredeductInventoryReqDTO reqDTO) {
        if (Objects.isNull(reqDTO) || CollUtil.isEmpty(reqDTO.getItems())) {
            return Result.fail(GlobalResultCodeEnum.PARAM_ERROR, "商品不能为空");
        }

        int startBucket = startBucket(reqDTO.getUserId());
        List<InventoryItemReqDTO> succeeded = new ArrayList<>(reqDTO.getItems().size());

        for (InventoryItemReqDTO item : reqDTO.getItems()) {
            boolean success = deductOne(item.getSkuId(), startBucket, item.getQuantity());
            if (!success) {
                log.warn("==> 库存不足，开始回滚本次已扣减部分, tradeNo: {}, skuId: {}, 已扣: {}",
                        reqDTO.getTradeNo(), item.getSkuId(), succeeded.size());
                // 补偿：把本次已经扣成功的还回去，避免半成功
                for (InventoryItemReqDTO deducted : succeeded) {
                    restoreOne(deducted.getSkuId(), startBucket, deducted.getQuantity());
                }
                return Result.fail(InventoryResultCodeEnum.INVENTORY_IS_EMPTY,
                        "商品[" + item.getSkuId() + "]库存不足");
            }
            succeeded.add(item);
        }

        // Redis 扣减成功后再异步落库
        inventoryMqProducer.sendStockChange(InventoryStock2DbMqDTO.builder()
                .bizType(InventoryOperateTypeEnum.PREDEDUCT.getCode())
                .bizNo(reqDTO.getTradeNo())
                .items(succeeded)
                .build());

        log.info("==> 预扣库存成功, tradeNo: {}, items: {}", reqDTO.getTradeNo(), succeeded.size());
        return Result.success();
    }

    @Override
    public Result<?> rollback(RollbackInventoryReqDTO reqDTO) {
        if (Objects.isNull(reqDTO) || CollUtil.isEmpty(reqDTO.getItems())) {
            return Result.fail(GlobalResultCodeEnum.PARAM_ERROR, "商品不能为空");
        }
        // 操作类型只允许 取消/超时/退款
        Integer bizType = reqDTO.getBizType();
        if (!InventoryOperateTypeEnum.CANCEL_ROLLBACK.getCode().equals(bizType)
                && !InventoryOperateTypeEnum.TIMEOUT_ROLLBACK.getCode().equals(bizType)
                && !InventoryOperateTypeEnum.REFUND_ROLLBACK.getCode().equals(bizType)) {
            return Result.fail(GlobalResultCodeEnum.PARAM_ERROR, "非法的回滚类型");
        }

        int startBucket = startBucket(reqDTO.getUserId());
        for (InventoryItemReqDTO item : reqDTO.getItems()) {
            boolean restored = restoreOne(item.getSkuId(), startBucket, item.getQuantity());
            if (!restored) {
                // Redis 未预热（可能已过期/被清），库存本来就不可售，只记日志，DB 账本仍要回滚
                log.warn("==> 回滚时 Redis 分桶不存在，跳过 Redis 归还, tradeNo: {}, skuId: {}",
                        reqDTO.getTradeNo(), item.getSkuId());
            }
        }

        inventoryMqProducer.sendStockChange(InventoryStock2DbMqDTO.builder()
                .bizType(bizType)
                .bizNo(reqDTO.getTradeNo())
                .items(reqDTO.getItems())
                .build());

        log.info("==> 库存回滚成功, tradeNo: {}, bizType: {}, items: {}",
                reqDTO.getTradeNo(), bizType, reqDTO.getItems().size());
        return Result.success();
    }

    @Override
    public Result<?> confirm(ConfirmInventoryReqDTO reqDTO) {
        if (Objects.isNull(reqDTO) || CollUtil.isEmpty(reqDTO.getItems())) {
            return Result.fail(GlobalResultCodeEnum.PARAM_ERROR, "商品不能为空");
        }

        // 支付确认只改 DB 账本（占用 -> 已售），Redis 可售库存已经在预扣时扣掉了
        inventoryMqProducer.sendStockChange(InventoryStock2DbMqDTO.builder()
                .bizType(InventoryOperateTypeEnum.CONFIRM.getCode())
                .bizNo(reqDTO.getTradeNo())
                .items(reqDTO.getItems())
                .build());

        log.info("==> 库存确认（支付成功）, tradeNo: {}, items: {}", reqDTO.getTradeNo(), reqDTO.getItems().size());
        return Result.success();
    }

    /**
     * 按 userId 计算起始桶（1-based），保证同一用户的请求落在同一个起始桶，回滚时可以原路退回
     */
    private int startBucket(Long userId) {
        long uid = Objects.isNull(userId) ? 0L : Math.abs(userId);
        return (int) (uid % defaultBucketNum) + 1;
    }

    /**
     * 扣减单个 SKU 的分桶库存
     */
    private boolean deductOne(Long skuId, int startBucket, Integer quantity) {
        String key = RedisKeyConstants.buildInventorySkuBucketKey(skuId);
        DefaultRedisScript<Long> script = buildLuaScript(PREDEDUCT_INVENTORY_LUA);
        Long result = redisTemplate.execute(script, List.of(key), startBucket, defaultBucketNum, quantity);
        return result == 1L;
    }

    /**
     * 归还单个 SKU 的分桶库存（还回起始桶）
     */
    private boolean restoreOne(Long skuId, int startBucket, Integer quantity) {
        String key = RedisKeyConstants.buildInventorySkuBucketKey(skuId);
        DefaultRedisScript<Long> script = buildLuaScript(ROLLBACK_INVENTORY_LUA);
        Long result = redisTemplate.execute(script, List.of(key), startBucket, quantity);
        return result == 1L;
    }

    /**
     * 构建 lua 脚本类
     */
    private DefaultRedisScript<Long> buildLuaScript(String path) {
        return Singleton.get(path, () -> {
            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setScriptSource(new ResourceScriptSource(new ClassPathResource(path)));
            script.setResultType(Long.class);
            return script;
        });
    }
}
