package com.redshop.product.biz.service.impl;

import cn.hutool.core.lang.Singleton;
import com.alibaba.fastjson.JSON;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.Result;
import com.redshop.product.biz.constant.MQConstants;
import com.redshop.product.biz.constant.RedisKeyConstants;
import com.redshop.product.biz.domain.dataobject.ProductCategoryDO;
import com.redshop.product.biz.domain.mapper.ProductCategoryDOMapper;
import com.redshop.product.biz.enums.ProductResultCodeEnum;
import com.redshop.product.biz.model.dto.UpdateProductCategoryMqDTO;
import com.redshop.product.biz.model.vo.FindProductCategoryRspVO;
import com.redshop.product.biz.model.vo.UpdateProductCategoryReqVO;
import com.redshop.product.biz.service.ProductService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 商品服务类
 *
 * @author Jason Feng
 * @since 2026-11-26 22:58
 */
@Slf4j
@Service
public class ProductServiceImpl implements ProductService {

    @Resource(name = "stringRedisTemplate")
    private StringRedisTemplate redisTemplate;
    @Resource
    private RocketMQTemplate rocketMQTemplate;
    @Resource
    private RedissonClient redissonClient;
    @Resource
    private ProductCategoryDOMapper categoryDOMapper;

    /**
     * 商品分类信息本地缓存（L1）。
     * <p>
     * - 极热点数据，不设置 expireAfterWrite，只按 maximumSize 淘汰；
     * - refreshAfterWrite：访问时由后台线程异步刷新，刷新期间读请求继续返回旧值，不会阻塞、也不会击穿 Redis；
     * - LoadingCache 的加载是单飞的，同一个 parentId 并发未命中只会回源一次。
     */
    private final LoadingCache<Long, List<FindProductCategoryRspVO>> CATEGORY_LOCAL_CACHE = Caffeine.newBuilder()
            .initialCapacity(200) // 设置初始容量为 200 个条目
            .maximumSize(200) // 设置缓存的最大容量为 200 个条目
            .refreshAfterWrite(Duration.ofMinutes(1)) // 1 分钟访问时异步刷新一次
            .recordStats()  // 开启统计，便于观察命中率
            .build(this::loadCategoriesByParentId);

    /**
     * 重建商品分类 Redis 缓存的 lua 脚本路径
     */
    private final static String REBUILD_CATEGORIES_LUA = "/lua/rebuild_categories.lua";

    /**
     * 接口：获取商品顶层分类
     */
    @Override
    public Result<?> getTopCategories() {
        return Result.success(getCategoriesByParentId(0L));
    }

    /**
     * 接口：根据 parentId 获取商品子级分类
     */
    @Override
    public Result<?> getChildrenCategories(Long id) {
        return Result.success(getCategoriesByParentId(id));
    }

    private List<FindProductCategoryRspVO> getCategoriesByParentId(Long parentId) {
        log.debug("查询商品分类开始, parentId={}", parentId);

        // 本地缓存（L1）：未命中由 loader 回源，refreshAfterWrite 到期后后台异步刷新
        return CATEGORY_LOCAL_CACHE.get(parentId);
    }

    /**
     * L1 加载器：Redis（L2） -> DB。
     * <p>
     * 同一个 parentId 的加载由 Caffeine 保证单飞，并发未命中只会有一个线程执行到这里；
     * 加载异常时不会写入缓存，下一次请求会重新尝试。
     */
    private List<FindProductCategoryRspVO> loadCategoriesByParentId(Long parentId) {
        log.debug("本地缓存未命中, parentId={}, 尝试查询 Redis", parentId);

        // 1. Redis（L2）
        String key = RedisKeyConstants.PRODUCT_CATEGORIES_KEY;
        String json = (String) redisTemplate.opsForHash().get(key, String.valueOf(parentId));
        if (json != null) {
            List<FindProductCategoryRspVO> result = JSON.parseArray(json, FindProductCategoryRspVO.class);
            log.debug("Redis 缓存命中, key={}, parentId={}, size={}", key, parentId, result.size());
            return result;
        }

        // json == null 时，区分“该 parentId 无子分类” 还是 “缓存整体未加载”
        if (redisTemplate.hasKey(key)) {
            // hash 存在但 field 不存在 → 确实无子分类，返回空列表（会被缓存，防穿透）
            return Collections.emptyList();
        }

        // 2. 未命中，查 DB 全量，按 parentId 分组并直接转 VO
        log.info("本地缓存与 Redis 均未命中, 回源 DB 加载全量分类, parentId={}", parentId);
        List<ProductCategoryDO> all = categoryDOMapper.selectAll();
        Map<Long, List<FindProductCategoryRspVO>> voGrouped = buildVoGrouped(all);

        // 显式构造 Map<String, String>，与读取侧序列化完全对齐
        Map<String, String> cacheMap = voGrouped.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> String.valueOf(e.getKey()),
                        e -> JSON.toJSONString(e.getValue())
                ));

        // 3. 重建 Redis（L2）
        redisTemplate.opsForHash().putAll(RedisKeyConstants.PRODUCT_CATEGORIES_KEY, cacheMap);

        // 当前 parentId 可能没有子节点，返回空列表避免反复穿透
        return voGrouped.getOrDefault(parentId, Collections.emptyList());
    }

    /**
     * 全量 DO 按 parentId 分组并转 VO
     */
    private Map<Long, List<FindProductCategoryRspVO>> buildVoGrouped(List<ProductCategoryDO> all) {
        Map<Long, List<ProductCategoryDO>> doGrouped = all.stream()
                .sorted(Comparator.comparing(ProductCategoryDO::getSort))
                .collect(Collectors.groupingBy(ProductCategoryDO::getParentId));

        Set<Long> allParentIds = doGrouped.keySet();
        return doGrouped.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().stream()
                                .map(item -> toVO(item, allParentIds))
                                .collect(Collectors.toList())
                ));
    }

    private FindProductCategoryRspVO toVO(ProductCategoryDO categoryDO, Set<Long> allParentIds) {
        return FindProductCategoryRspVO.builder()
                .id(categoryDO.getId())
                .name(categoryDO.getName())
                .image(categoryDO.getImage())
                .level(categoryDO.getLevel())
                .sort(categoryDO.getSort())
                .hasChildren(allParentIds.contains(categoryDO.getId()))
                .build();
    }

    @Override
    public Result<?> updateCategories(UpdateProductCategoryReqVO reqVO) {
        // 构建分布式锁 Key
        String lockKey = RedisKeyConstants.PRODUCT_UPDATE_CATEGORY_LOCK_KEY;
        // 获取分布式锁对象
        RLock lock = redissonClient.getLock(lockKey);
        // 若获取锁失败，说明有其他人正在修改，直接抛出业务异常
        if (!lock.tryLock()) {
            log.warn("==> 商品分类正在被其他人修改，直接返回, lockKey: {}", lockKey);
            throw new BusinessException(ProductResultCodeEnum.CATEGORY_UPDATE_ERROR);
        }

        // 获取锁成功，开始执行修改逻辑
        try {
            ProductCategoryDO categoryDO = categoryDOMapper.selectByPrimaryKey(reqVO.getId());
            if (categoryDO == null) {
                throw new BusinessException(ProductResultCodeEnum.CATEGORY_NOT_EXIST);
            }
            boolean isNeedUpdate = false;

            // 分类名称
            String name = reqVO.getName();
            if (!StringUtils.isEmpty(name) && !StringUtils.equals(categoryDO.getName(), name)) {
                isNeedUpdate = true;
                categoryDO.setName(name);
            }

            // 分类图片
            String image = reqVO.getImage();
            if (!StringUtils.isEmpty(image) && !StringUtils.equals(categoryDO.getImage(), image)) {
                isNeedUpdate = true;
                categoryDO.setImage(image);
            }

            // 分类顺序
            Integer sort = reqVO.getSort();
            if (!Objects.isNull(sort) && !Objects.equals(categoryDO.getSort(), sort)) {
                isNeedUpdate = true;
                categoryDO.setSort(sort);
            }

            if (isNeedUpdate) {
                categoryDOMapper.updateByPrimaryKeySelective(categoryDO);
                log.info("更新商品分类，categoryDO={}", JSON.toJSONString(categoryDO));
            }

            // 使用 lua 脚本原子重建 Redis 中的商品分类数据
            DefaultRedisScript<Long> rebuildCategoriesScript = Singleton.get(REBUILD_CATEGORIES_LUA, () -> {
                DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
                // Lua 脚本路径
                redisScript.setScriptSource(new ResourceScriptSource(new ClassPathResource(REBUILD_CATEGORIES_LUA)));
                // 返回值类型
                redisScript.setResultType(Long.class);
                return redisScript;
            });

            // 全量重载 DB，重建所有分片
            List<ProductCategoryDO> all = categoryDOMapper.selectAll();
            Map<Long, List<FindProductCategoryRspVO>> voGrouped = buildVoGrouped(all);

            List<String> args = new ArrayList<>(voGrouped.size() * 2);
            voGrouped.forEach((parentId, list) -> {
                args.add(String.valueOf(parentId));
                args.add(JSON.toJSONString(list));
            });

            try {
                redisTemplate.execute(
                        rebuildCategoriesScript,
                        List.of(RedisKeyConstants.PRODUCT_CATEGORIES_KEY),
                        args.toArray()
                );
            } catch (Exception e) {
                log.error("商品分类 Redis 重建失败, size={}", voGrouped.size(), e);
                throw new BusinessException(ProductResultCodeEnum.CATEGORY_UPDATE_ERROR);
            }
            log.info("商品分类 Redis 重建完成, size={}", voGrouped.size());

            // 本实例立即生效；其它实例靠 MQ 广播立即刷新，refreshAfterWrite 只是兜底
            refreshLocalCache(voGrouped);

            // 发送 MQ 广播，通知所有实例刷新各自的 L1
            UpdateProductCategoryMqDTO mqDTO = UpdateProductCategoryMqDTO.builder()
                    .id(categoryDO.getId())
                    .name(categoryDO.getName())
                    .image(categoryDO.getImage())
                    .sort(categoryDO.getSort())
                    .build();
            Message<String> message = MessageBuilder.withPayload(JSON.toJSONString(mqDTO)).build();

            rocketMQTemplate.asyncSend(MQConstants.TOPIC_UPDATE_PRODUCT_CATEGORY_LOCAL_CACHE, message,
                    new SendCallback() {
                        @Override
                        public void onSuccess(SendResult sendResult) {
                            log.info("==> 【更新商品分类】广播 MQ 发送成功，SendResult: {}", sendResult);
                        }

                        @Override
                        public void onException(Throwable throwable) {
                            log.error("==> 【更新商品分类】广播 MQ 发送异常，等待 refreshAfterWrite 兜底: ", throwable);
                        }
                    }
            );
        } finally {
            // 只释放当前线程持有的锁
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return Result.success();
    }

    @Override
    public void refreshLocalCacheFromRedis() {
        Map<Object, Object> entries = redisTemplate.opsForHash()
                .entries(RedisKeyConstants.PRODUCT_CATEGORIES_KEY);
        if (entries.isEmpty()) {
            // Redis 中没有数据（被清空等），直接失效 L1，下一次读会回源 DB 重建
            CATEGORY_LOCAL_CACHE.invalidateAll();
            log.warn("Redis 中暂无商品分类数据，已失效本实例 L1");
            return;
        }

        Map<Long, List<FindProductCategoryRspVO>> voGrouped = new HashMap<>(entries.size());
        entries.forEach((k, v) -> voGrouped.put(
                Long.valueOf(k.toString()),
                JSON.parseArray(v.toString(), FindProductCategoryRspVO.class)));

        refreshLocalCache(voGrouped);
    }

    /**
     * 用给定分片数据整体替换本实例 L1
     */
    private void refreshLocalCache(Map<Long, List<FindProductCategoryRspVO>> voGrouped) {
        Map<Long, List<FindProductCategoryRspVO>> cacheMap = CATEGORY_LOCAL_CACHE.asMap();
        // 先覆盖新数据，旧 key 仍在，读请求始终能命中
        cacheMap.putAll(voGrouped);
        // 再删掉新数据里不存在的旧 key（分类几乎不会删，但保留正确性）
        cacheMap.keySet().removeIf(k -> !voGrouped.containsKey(k));
        log.info("本实例 L1 已刷新, size={}", voGrouped.size());
    }
}
