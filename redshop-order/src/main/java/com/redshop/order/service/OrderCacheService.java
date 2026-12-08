package com.redshop.order.service;

import com.alibaba.fastjson.JSON;
import com.redshop.order.constant.RedisKeyConstants;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.model.dto.OrderCacheDTO;
import jakarta.annotation.Resource;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 订单查询缓存
 * <p>
 * 详情：key=order:{orderId}，Hash 结构，info 存订单信息，status 存订单状态（状态高频变，单独存）；
 * 列表：key=order:list:{userId}:{status}，ZSet，member=orderId，score=创建时间。
 * <p>
 * 所有批量操作都走 pipeline，避免列表页 N 个订单 N 次网络往返。
 * 一致性策略：DB 为准，缓存只是加速；状态变更时只更新 status 并删掉 info，下次读详情时重建。
 *
 * @author Jason Feng
 * @since 2026-12-07 21:30
 */
@Slf4j
@Component
public class OrderCacheService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 缓存单个订单详情
     */
    public void cacheOrderDetail(OrderCacheDTO cacheDTO) {
        cacheOrderDetails(Collections.singletonList(cacheDTO));
    }

    /**
     * 批量缓存订单详情（pipeline：HSET info + HSET status + EXPIRE）
     */
    public void cacheOrderDetails(List<OrderCacheDTO> cacheDTOs) {
        if (Objects.isNull(cacheDTOs) || cacheDTOs.isEmpty()) {
            return;
        }
        redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                for (OrderCacheDTO cacheDTO : cacheDTOs) {
                    String key = RedisKeyConstants.buildOrderKey(cacheDTO.getDetail().getOrderId());
                    ops.opsForHash().put(key, RedisKeyConstants.ORDER_FIELD_INFO, JSON.toJSONString(cacheDTO));
                    ops.opsForHash().put(key, RedisKeyConstants.ORDER_FIELD_STATUS,
                            String.valueOf(cacheDTO.getDetail().getOrderStatus()));
                    ops.expire(key, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                }
                return null;
            }
        });
    }

    /**
     * 读取单个订单详情（HMGET 一次拿 info + status）
     *
     * @return null 表示未命中
     */
    public OrderCacheDTO getOrderDetail(Long orderId) {
        String key = RedisKeyConstants.buildOrderKey(orderId);
        List<Object> values = redisTemplate.opsForHash().multiGet(key,
                Arrays.asList(RedisKeyConstants.ORDER_FIELD_INFO, RedisKeyConstants.ORDER_FIELD_STATUS));
        return parseCacheDTO(orderId, values);
    }

    /**
     * 批量读取订单详情（pipeline：每个订单一次 HMGET）
     *
     * @param orderIds 订单号
     * @return 与入参顺序一致，未命中为 null
     */
    @SuppressWarnings("unchecked")
    public List<OrderCacheDTO> getOrderDetails(List<Long> orderIds) {
        if (Objects.isNull(orderIds) || orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Object> results = redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                for (Long orderId : orderIds) {
                    ops.opsForHash().multiGet(RedisKeyConstants.buildOrderKey(orderId),
                            Arrays.asList(RedisKeyConstants.ORDER_FIELD_INFO, RedisKeyConstants.ORDER_FIELD_STATUS));
                }
                return null;
            }
        });

        List<OrderCacheDTO> result = new ArrayList<>(orderIds.size());
        for (int i = 0; i < orderIds.size(); i++) {
            Object item = i < results.size() ? results.get(i) : null;
            result.add(item instanceof List ? parseCacheDTO(orderIds.get(i), (List<Object>) item) : null);
        }
        return result;
    }

    /**
     * 解析 HMGET 结果
     */
    private OrderCacheDTO parseCacheDTO(Long orderId, List<Object> values) {
        if (Objects.isNull(values) || values.isEmpty() || Objects.isNull(values.get(0))) {
            return null;
        }
        OrderCacheDTO cacheDTO;
        try {
            cacheDTO = JSON.parseObject(String.valueOf(values.get(0)), OrderCacheDTO.class);
        } catch (Exception e) {
            log.warn("==> 订单缓存解析失败，按未命中处理, orderId: {}", orderId, e);
            return null;
        }
        if (Objects.isNull(cacheDTO) || Objects.isNull(cacheDTO.getDetail())) {
            return null;
        }
        // 状态以 hash 的 status 字段为准（info 里的状态可能已经过期）
        if (values.size() > 1 && Objects.nonNull(values.get(1))) {
            cacheDTO.getDetail().setOrderStatus(Integer.valueOf(String.valueOf(values.get(1))));
        }
        return cacheDTO;
    }

    /**
     * 状态变更后同步缓存（pipeline）
     * <p>
     * 详情缓存：只更新 status，删掉 info 让下次读时重建（避免重写整份详情）；
     * 列表索引：索引已构建时把订单从旧状态 ZSet 移到新状态 ZSet，未构建则跳过（下次查询会从 DB 重建）。
     */
    public void updateOrderStatus(Long userId, Long orderId, Integer fromStatus, Integer toStatus) {
        String key = RedisKeyConstants.buildOrderKey(orderId);
        String allKey = RedisKeyConstants.buildOrderListKey(userId, 0);

        // 先确认缓存是否存在、索引是否有该订单（pipeline 一次拿两个结果）
        List<Object> checkResults = redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                ops.hasKey(key);
                ops.opsForZSet().score(allKey, orderId);
                return null;
            }
        });
        boolean detailCached = Boolean.TRUE.equals(checkResults.get(0));
        Object scoreObj = checkResults.size() > 1 ? checkResults.get(1) : null;
        Double score = scoreObj instanceof Number ? ((Number) scoreObj).doubleValue() : null;

        if (!detailCached && Objects.isNull(score)) {
            return;
        }

        String fromKey = RedisKeyConstants.buildOrderListKey(userId, fromStatus);
        String toKey = RedisKeyConstants.buildOrderListKey(userId, toStatus);
        redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                if (detailCached) {
                    ops.opsForHash().put(key, RedisKeyConstants.ORDER_FIELD_STATUS, String.valueOf(toStatus));
                    ops.opsForHash().delete(key, RedisKeyConstants.ORDER_FIELD_INFO);
                    ops.expire(key, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                }
                if (Objects.nonNull(score)) {
                    ops.opsForZSet().remove(fromKey, orderId);
                    ops.opsForZSet().add(toKey, orderId, score);
                    ops.expire(toKey, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                }
                return null;
            }
        });
    }

    /**
     * 分页取订单 ID + 总数（pipeline：ZREVRANGE + ZCARD）
     *
     * @return null 表示列表索引还未构建
     */
    @SuppressWarnings("unchecked")
    public OrderIdPage rangeOrderIds(Long userId, Integer status, long offset, long limit) {
        String key = RedisKeyConstants.buildOrderListKey(userId, status);
        if (!redisTemplate.hasKey(key)) {
            return null;
        }
        List<Object> results = redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                ops.opsForZSet().reverseRange(key, offset, offset + limit - 1);
                ops.opsForZSet().zCard(key);
                return null;
            }
        });

        Set<Object> ids = results.isEmpty() ? null : (Set<Object>) results.get(0);
        Long total = results.size() > 1 && results.get(1) instanceof Number
                ? ((Number) results.get(1)).longValue() : 0L;
        List<Long> orderIds = Objects.isNull(ids) ? Collections.emptyList()
                : ids.stream().map(id -> Long.valueOf(String.valueOf(id))).collect(Collectors.toList());
        return new OrderIdPage(orderIds, total);
    }

    /**
     * 从 DB 重建用户订单索引
     * <p>
     * all 索引缺失时全量重建（all + 各状态）；all 在但当前状态索引缺失时只补建该状态，
     * 避免“状态 ZSet 过期 → 每次都回源 DB”的缓存穿透。
     *
     * @param userId 用户
     * @param orders 用户全部订单（selectAllByBuyer）
     * @param status 本次查询的状态，0 表示全部
     */
    public void rebuildOrderIndex(Long userId, List<TradeOrderDO> orders, Integer status) {
        if (Objects.isNull(orders) || orders.isEmpty()) {
            return;
        }
        String allKey = RedisKeyConstants.buildOrderListKey(userId, 0);
        boolean allExists = Boolean.TRUE.equals(redisTemplate.hasKey(allKey));

        boolean queryAll = Objects.isNull(status) || Objects.equals(0, status);
        String statusKey = queryAll ? null : RedisKeyConstants.buildOrderListKey(userId, status);
        boolean statusExists = Objects.nonNull(statusKey) && Boolean.TRUE.equals(redisTemplate.hasKey(statusKey));
        if (allExists && (queryAll || statusExists)) {
            return;
        }

        List<TradeOrderDO> statusOrders = queryAll ? orders
                : orders.stream().filter(order -> Objects.equals(order.getOrderStatus(), status)).toList();

        redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                // all 索引缺失：全量重建（all + 各状态）
                if (!allExists) {
                    for (TradeOrderDO order : orders) {
                        long score = score(order);
                        ops.opsForZSet().add(allKey, order.getOrderId(), score);
                        ops.opsForZSet().add(RedisKeyConstants.buildOrderListKey(userId, order.getOrderStatus()),
                                order.getOrderId(), score);
                    }
                    ops.expire(allKey, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                    orders.stream().map(TradeOrderDO::getOrderStatus).filter(Objects::nonNull).distinct()
                            .forEach(orderStatus -> ops.expire(
                                    RedisKeyConstants.buildOrderListKey(userId, orderStatus),
                                    RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS));
                }
                // all 在、当前状态索引缺失：只补建这个状态
                if (Objects.nonNull(statusKey) && !statusExists && !statusOrders.isEmpty()) {
                    for (TradeOrderDO order : statusOrders) {
                        ops.opsForZSet().add(statusKey, order.getOrderId(), score(order));
                    }
                    ops.expire(statusKey, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                }
                return null;
            }
        });
        log.info("==> 订单列表索引重建完成, userId: {}, status: {}, 订单数: {}", userId, status, orders.size());
    }

    /**
     * 订单创建后增量刷新列表索引
     * <p>
     * 1. 清掉「该状态无订单」的负缓存，保证新订单立即可见；
     * 2. 只有 all 索引已存在时才增量写 ZSet——否则只写一条会导致列表不完整，
     * 交给下次查询从 DB 全量重建。
     */
    public void cacheCreatedOrders(Long userId, List<TradeOrderDO> orders) {
        if (Objects.isNull(userId) || Objects.isNull(orders) || orders.isEmpty()) {
            return;
        }

        List<String> emptyKeys = new ArrayList<>();
        emptyKeys.add(RedisKeyConstants.buildOrderListEmptyKey(userId, 0));
        for (TradeOrderDO order : orders) {
            emptyKeys.add(RedisKeyConstants.buildOrderListEmptyKey(userId, order.getOrderStatus()));
        }
        redisTemplate.delete(emptyKeys);

        String allKey = RedisKeyConstants.buildOrderListKey(userId, 0);
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(allKey))) {
            return;
        }

        redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, Object> ops = (RedisOperations) operations;
                for (TradeOrderDO order : orders) {
                    long score = score(order);
                    ops.opsForZSet().add(allKey, order.getOrderId(), score);
                    String statusKey = RedisKeyConstants.buildOrderListKey(userId, order.getOrderStatus());
                    ops.opsForZSet().add(statusKey, order.getOrderId(), score);
                    ops.expire(statusKey, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                }
                ops.expire(allKey, RedisKeyConstants.ORDER_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
                return null;
            }
        });
        log.info("==> 新订单已写入列表索引, userId: {}, 订单数: {}", userId, orders.size());
    }

    /**
     * 是否已标记「该状态无订单」
     */
    public boolean isOrderListEmpty(Long userId, Integer status) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(RedisKeyConstants.buildOrderListEmptyKey(userId, status)));
    }

    /**
     * 标记「该状态无订单」，短 TTL 防止缓存穿透
     */
    public void markOrderListEmpty(Long userId, Integer status) {
        redisTemplate.opsForValue().set(RedisKeyConstants.buildOrderListEmptyKey(userId, status), "1",
                RedisKeyConstants.ORDER_LIST_EMPTY_EXPIRE_SECONDS, TimeUnit.SECONDS);
    }

    private long score(TradeOrderDO order) {
        return Objects.isNull(order.getCreateTime())
                ? System.currentTimeMillis()
                : order.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 订单列表一页数据：订单号 + 总数
     */
    @Getter
    public static class OrderIdPage {

        private final List<Long> orderIds;
        private final long totalCount;

        public OrderIdPage(List<Long> orderIds, long totalCount) {
            this.orderIds = orderIds;
            this.totalCount = totalCount;
        }

    }
}
