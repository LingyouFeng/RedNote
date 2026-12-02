package com.redshop.inventory.biz.service.impl;

import cn.hutool.core.lang.Singleton;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.Result;
import com.rednote.context.holder.LoginUserContextHolder;
import com.redshop.inventory.biz.constant.RedisKeyConstants;
import com.redshop.inventory.biz.domain.dataobject.InventoryDO;
import com.redshop.inventory.biz.domain.mapper.InventoryDOMapper;
import com.redshop.inventory.biz.enums.InventoryResultCodeEnum;
import com.redshop.inventory.biz.model.vo.PredeductInventoryReqVO;
import com.redshop.inventory.biz.service.InventoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *
 * @author Jason Feng
 * @since 2026-12-01 22:24
 */
@Slf4j
@Service
public class InventoryServiceImpl implements InventoryService {

    @Value("${inventory.default.bucketNum:3}")
    private Integer defaultBucketNum;

    @Resource(name = "stringRedisTemplate")
    private StringRedisTemplate redisTemplate;
    @Resource
    private InventoryDOMapper inventoryDOMapper;

    // 预热商品 sku 库存的 lua 脚本路径
    private static final String PREHEAT_INVENTORY_LUA = "lua/preheat_inventory.lua";
    // 查询商品 sku 可售库存的 lua 脚本路径
    private static final String QUERY_INVENTORY_LUA = "lua/query_inventory.lua";
    // 预扣减商品 sku 可售库存的 lua 脚本路径
    private static final String PREDEDUCT_INVENTORY_LUA = "lua/prededuct_inventory.lua";


    @Override
    public Result<?> preheat(Long skuId) {
        InventoryDO inventoryDO = inventoryDOMapper.selectByPrimaryKey(skuId);
        if (inventoryDO == null) {
            log.info("预热商品库存，库存信息不存在，skuId:{}", skuId);
            throw new BusinessException(InventoryResultCodeEnum.INVENTORY_NOT_EXIST);
        }
        // 获取可售库存
        int availableStock = inventoryDO.getAvailableStock();
        // 获取 sku 库存分桶 redis key
        String key = RedisKeyConstants.buildInventorySkuBucketKey(inventoryDO.getSkuId());
        // 构建 lua 脚本
        DefaultRedisScript<Long> script = buildLuaScript(PREHEAT_INVENTORY_LUA, Long.class);
        // 执行 redis lua 脚本
        Long result = redisTemplate.execute(script,
                List.of(key),
                String.valueOf(defaultBucketNum),
                String.valueOf(availableStock),
                String.valueOf(RedisKeyConstants.INVENTORY_SKU_BUCKET_EXPIRE_SECONDS));

        if (result == -1L) {
            throw new BusinessException(InventoryResultCodeEnum.PREHEAT_ALREADY_DONE);
        }
        return Result.success();
    }

    @Override
    public Result<?> query(Long skuId) {
        // 获取 sku 库存分桶 redis key
        String key = RedisKeyConstants.buildInventorySkuBucketKey(skuId);
        // 构建 lua 脚本
        DefaultRedisScript<Long> script = buildLuaScript(QUERY_INVENTORY_LUA, Long.class);
        // 执行 redis lua 脚本
        Long sum = redisTemplate.execute(script, List.of(key), String.valueOf(defaultBucketNum));

        return Result.success(sum);
    }

    @Override
    public Result<?> prededuct(PredeductInventoryReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();
        int startBucket = (int) (userId % defaultBucketNum) + 1;
        log.info("开始预扣减的桶号，startBucket:{}", startBucket);

        // 获取 sku 库存分桶 redis key
        String key = RedisKeyConstants.buildInventorySkuBucketKey(reqVO.getSkuId());
        // 构建 lua 脚本
        DefaultRedisScript<Long> script = buildLuaScript(PREDEDUCT_INVENTORY_LUA, Long.class);
        // 执行 redis lua 脚本
        Long result = redisTemplate.execute(script,
                List.of(key),
                String.valueOf(startBucket),
                String.valueOf(defaultBucketNum),
                String.valueOf(reqVO.getQuantity()));

        if (result == 0L) {
            throw new BusinessException(InventoryResultCodeEnum.INVENTORY_IS_EMPTY);
        }
        return Result.success();
    }

    /**
     * 构建并缓存 Lua 脚本对象。
     *
     * <p>脚本对象构造完成后是只读的，可安全跨线程复用；这里用 {@link Singleton#get}
     * 按 luaPath 做单例缓存，避免每次调用都重新读取 classpath 资源、重新解析脚本内容。
     *
     * @param luaPath    classpath 下的脚本相对路径（如 "lua/prededuct_inventory.lua"，<b>不要</b>带 "classpath:" 前缀）
     * @param resultType Lua 脚本返回值的 Java 反序列化类型，必须与脚本实际 return 的类型严格匹配。
     *                   类型不匹配会在 execute 时反序列化报错。
     * @param <T>        返回值类型
     * @return 缓存后的 DefaultRedisScript 实例
     */
    private <T> DefaultRedisScript<T> buildLuaScript(String luaPath, Class<T> resultType) {
        return Singleton.get(luaPath, () -> {
            DefaultRedisScript<T> redisScript = new DefaultRedisScript<>();
            redisScript.setScriptSource(new ResourceScriptSource(new ClassPathResource(luaPath)));
            redisScript.setResultType(resultType);
            return redisScript;
        });
    }
}
