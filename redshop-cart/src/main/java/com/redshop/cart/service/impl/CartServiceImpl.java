package com.redshop.cart.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Singleton;
import com.alibaba.fastjson.JSON;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.Result;
import com.rednote.context.holder.LoginUserContextHolder;
import com.redshop.cart.constant.RedisKeyConstants;
import com.redshop.cart.domain.dataobject.CartDO;
import com.redshop.cart.domain.mapper.CartDOMapper;
import com.redshop.cart.enums.CartOperateTypeEnum;
import com.redshop.cart.enums.CartResultCodeEnum;
import com.redshop.cart.model.dto.CartItemCacheDTO;
import com.redshop.cart.model.dto.CartOperateMqDTO;
import com.redshop.cart.model.vo.*;
import com.redshop.cart.mq.CartMqProducer;
import com.redshop.cart.rpc.ProductRpcService;
import com.redshop.cart.rpc.StoreRpcService;
import com.redshop.cart.service.CartService;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 购物车服务
 * <p>
 * 存储结构：每个用户一个 Redis ZSet，key = cart:{userId}
 * - member：购物车项 JSON（{@link CartItemCacheDTO}，商品信息与数量放在一起）
 * - score：加购时间戳（毫秒）
 * <p>
 * 读写路径：Redis（主存储）-> 未命中回源 DB 并回填；写操作只改 Redis，
 * 之后发 MQ 异步把「最终数量」落库到 cart 表。
 *
 * @author Jason Feng
 * @since 2026-11-29 17:35
 */
@Slf4j
@Service
public class CartServiceImpl implements CartService {

    @Resource(name = "stringRedisTemplate")
    private StringRedisTemplate redisTemplate;
    @Resource
    private CartDOMapper cartDOMapper;
    @Resource
    private CartMqProducer cartMqProducer;
    @Resource
    private ProductRpcService productRpcService;
    @Resource
    private StoreRpcService storeRpcService;

    // 添加购物车 lua 脚本路径
    private static final String CART_ADD_LUA = "/lua/cart_add.lua";
    // 设置购物车数量 lua 脚本路径
    private static final String CART_SET_QUANTITY_LUA = "/lua/cart_set_quantity.lua";
    // 删除购物车 lua 脚本路径
    private static final String CART_DELETE_LUA = "/lua/cart_delete.lua";
    // 单个 SKU 最多购买件数
    private static final int MAX_QUANTITY = 99;
    // 商品状态：已上架
    private static final int STATUS_ON_SALE = 2;
    // 商品状态：已售罄（购物车里仍可展示，标记为暂不可购买）
    private static final int STATUS_SOLD_OUT = 4;
    // 未知店铺兜底名称
    private static final String UNKNOWN_STORE_NAME = "未知店铺";


    @Override
    public Result<?> addCart(AddCartReqVO reqVO) {
        Long userId = getCurrentUserId();
        int quantity = Objects.isNull(reqVO.getQuantity()) ? 1 : reqVO.getQuantity();
        checkQuantity(quantity);

        // 校验商品可售，同时拿到商品信息快照写进缓存
        CartSkuRspDTO sku = productRpcService.findCartSku(reqVO.getSkuId());
        if (Objects.isNull(sku) || Boolean.TRUE.equals(sku.getSkuDeleted()) || Boolean.TRUE.equals(sku.getSpuDeleted())) {
            throw new BusinessException(CartResultCodeEnum.SKU_NOT_EXIST);
        }
        if (!Objects.equals(sku.getSkuStatus(), STATUS_ON_SALE) || !Objects.equals(sku.getSpuStatus(), STATUS_ON_SALE)) {
            throw new BusinessException(CartResultCodeEnum.SKU_OFF_SALE);
        }

        long now = System.currentTimeMillis();
        CartItemCacheDTO payload = CartItemCacheDTO.builder()
                .skuId(sku.getSkuId())
                .spuId(sku.getSpuId())
                .storeId(sku.getStoreId())
                .quantity(0)
                .addTime(now)
                .title(sku.getSpuTitle())
                .image(firstNotBlank(sku.getSkuImage(), sku.getMainImage()))
                .specText(sku.getSpecText())
                .price(sku.getPrice())
                .skuStatus(sku.getSkuStatus())
                .spuStatus(sku.getSpuStatus())
                .build();

        // 1. 写 Redis（Lua 里完成累加，返回最终数量）
        Long finalQuantity = addCacheItem(userId, sku.getSkuId(), quantity, payload, now);
        log.info("用户 {} 加入购物车, skuId: {}, 本次: {}, 最终: {}", userId, sku.getSkuId(), quantity, finalQuantity);

        // 2. 异步落库
        cartMqProducer.send(CartOperateMqDTO.builder()
                .userId(userId)
                .operateType(CartOperateTypeEnum.UPSERT.getCode())
                .skuId(sku.getSkuId())
                .spuId(sku.getSpuId())
                .storeId(sku.getStoreId())
                .quantity(finalQuantity.intValue())
                .opTime(now)
                .build());

        return Result.success();
    }

    @Override
    public Result<FindCartRspVO> findCart() {
        Long userId = getCurrentUserId();

        List<CartItemCacheDTO> items = loadCart(userId);
        if (CollUtil.isEmpty(items)) {
            return Result.success(emptyCart());
        }

        // 实时商品信息：优先用商品服务的最新价格/状态，服务不可用时退回缓存快照
        List<Long> skuIds = items.stream().map(CartItemCacheDTO::getSkuId).collect(Collectors.toList());
        Map<Long, CartSkuRspDTO> skuIdAndSkuMap = productRpcService.findCartSkuList(skuIds).stream()
                .collect(Collectors.toMap(CartSkuRspDTO::getSkuId, sku -> sku, (a, b) -> a));

        List<Long> storeIds = items.stream()
                .map(CartItemCacheDTO::getStoreId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, FindStoreRspDTO> storeIdAndStoreMap = storeRpcService.findByIds(storeIds).stream()
                .collect(Collectors.toMap(FindStoreRspDTO::getId, store -> store, (a, b) -> a));

        // 按店铺分组，店铺按 storeId 升序，店内按加购时间倒序（缓存本身就是倒序）
        Map<Long, CartStoreGroupRspVO> storeIdAndGroupMap = new TreeMap<>();
        int totalQuantity = 0;
        BigDecimal totalPrice = BigDecimal.ZERO;

        for (CartItemCacheDTO item : items) {
            CartSkuRspDTO live = skuIdAndSkuMap.get(item.getSkuId());

            String title = Objects.nonNull(live) ? live.getSpuTitle() : item.getTitle();
            String image = Objects.nonNull(live) ? firstNotBlank(live.getSkuImage(), live.getMainImage()) : item.getImage();
            BigDecimal price = Objects.nonNull(live) ? live.getPrice() : item.getPrice();
            Integer skuStatus = Objects.nonNull(live) ? live.getSkuStatus() : item.getSkuStatus();
            Integer spuStatus = Objects.nonNull(live) ? live.getSpuStatus() : item.getSpuStatus();
            boolean deleted = Objects.nonNull(live)
                    && (Boolean.TRUE.equals(live.getSkuDeleted()) || Boolean.TRUE.equals(live.getSpuDeleted()));
            boolean invalid = isInvalid(deleted, skuStatus, spuStatus);

            Long storeId = Objects.isNull(item.getStoreId()) ? 0L : item.getStoreId();
            FindStoreRspDTO store = storeIdAndStoreMap.get(item.getStoreId());
            CartStoreGroupRspVO group = storeIdAndGroupMap.computeIfAbsent(storeId, key ->
                    CartStoreGroupRspVO.builder()
                            .storeId(item.getStoreId())
                            .storeName(Objects.nonNull(store) ? store.getStoreName() : UNKNOWN_STORE_NAME)
                            .storeLogo(Objects.nonNull(store) ? store.getStoreLogo() : null)
                            .items(new ArrayList<>())
                            .build());

            BigDecimal amount = null;
            if (!invalid && Objects.nonNull(price)) {
                amount = price.multiply(BigDecimal.valueOf(item.getQuantity()));
                totalPrice = totalPrice.add(amount);
            }
            totalQuantity += Objects.isNull(item.getQuantity()) ? 0 : item.getQuantity();

            group.getItems().add(CartItemRspVO.builder()
                    .skuId(item.getSkuId())
                    .spuId(Objects.nonNull(live) ? live.getSpuId() : item.getSpuId())
                    .title(title)
                    .image(image)
                    .specText(Objects.nonNull(live) ? live.getSpecText() : item.getSpecText())
                    .price(price)
                    .quantity(item.getQuantity())
                    .amount(amount)
                    .status(skuStatus)
                    .invalid(invalid)
                    .build());
        }

        return Result.success(FindCartRspVO.builder()
                .stores(new ArrayList<>(storeIdAndGroupMap.values()))
                .totalQuantity(totalQuantity)
                .totalPrice(totalPrice)
                .build());
    }

    @Override
    public Result<?> updateQuantity(UpdateCartQuantityReqVO reqVO) {
        Long userId = getCurrentUserId();
        int quantity = reqVO.getQuantity();
        checkQuantity(quantity);

        CartItemCacheDTO item = getCacheItem(userId, reqVO.getSkuId());
        if (Objects.isNull(item)) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }

        if (!setCacheQuantity(userId, reqVO.getSkuId(), quantity)) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }

        cartMqProducer.send(CartOperateMqDTO.builder()
                .userId(userId)
                .operateType(CartOperateTypeEnum.UPSERT.getCode())
                .skuId(reqVO.getSkuId())
                .spuId(item.getSpuId())
                .storeId(item.getStoreId())
                .quantity(quantity)
                .opTime(System.currentTimeMillis())
                .build());

        return Result.success();
    }

    @Override
    public Result<?> deleteCart(DeleteCartReqVO reqVO) {
        Long userId = getCurrentUserId();
        List<Long> skuIds = reqVO.getSkuIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(skuIds)) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }

        int removed = 0;
        for (Long skuId : skuIds) {
            if (deleteCacheItem(userId, skuId)) {
                removed++;
                cartMqProducer.send(CartOperateMqDTO.builder()
                        .userId(userId)
                        .operateType(CartOperateTypeEnum.DELETE.getCode())
                        .skuId(skuId)
                        .opTime(System.currentTimeMillis())
                        .build());
            }
        }

        if (removed == 0) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }
        return Result.success();
    }

    @Override
    public Result<?> clearCart() {
        Long userId = getCurrentUserId();

        clearCache(userId);
        cartMqProducer.send(CartOperateMqDTO.builder()
                .userId(userId)
                .operateType(CartOperateTypeEnum.CLEAR.getCode())
                .opTime(System.currentTimeMillis())
                .build());

        return Result.success();
    }

    @Override
    public Result<Integer> getCartCount() {
        Long userId = getCurrentUserId();

        int total = loadCart(userId).stream()
                .mapToInt(item -> Objects.isNull(item.getQuantity()) ? 0 : item.getQuantity())
                .sum();
        return Result.success(total);
    }

    // ==================== Redis 操作 ====================

    /**
     * 读取购物车：缓存未命中时回源 DB 并回填
     */
    private List<CartItemCacheDTO> loadCart(Long userId) {
        List<CartItemCacheDTO> items = listCache(userId);
        if (CollUtil.isNotEmpty(items)) {
            return items;
        }
        // 缓存里没有：若打过「已加载」标记（含清空），直接按空购物车处理
        if (isCacheLoaded(userId)) {
            return Collections.emptyList();
        }
        return rebuildCacheFromDb(userId);
    }

    /**
     * 查询整个购物车（按加购时间倒序），读到就续期
     */
    private List<CartItemCacheDTO> listCache(Long userId) {
        String key = RedisKeyConstants.buildCartKey(userId);
        Set<String> members = redisTemplate.opsForZSet().reverseRange(key, 0, -1);
        if (members == null || members.isEmpty()) {
            return Collections.emptyList();
        }
        renewCacheExpire(key, userId);

        List<CartItemCacheDTO> items = new ArrayList<>(members.size());
        for (String member : members) {
            CartItemCacheDTO item = parseCacheItem(member);
            if (Objects.nonNull(item)) {
                items.add(item);
            }
        }
        return items;
    }

    /**
     * 查询购物车中的某个 SKU
     */
    private CartItemCacheDTO getCacheItem(Long userId, Long skuId) {
        return listCache(userId).stream()
                .filter(item -> Objects.equals(item.getSkuId(), skuId))
                .findFirst()
                .orElse(null);
    }

    /**
     * 加入购物车（数量累加），返回该 SKU 的最终数量
     */
    private Long addCacheItem(Long userId, Long skuId, int delta, CartItemCacheDTO payload, long now) {
        DefaultRedisScript<Long> script = Singleton.get(CART_ADD_LUA, () -> buildScript(CART_ADD_LUA));
        return redisTemplate.execute(script,
                Collections.singletonList(RedisKeyConstants.buildCartKey(userId)),
                String.valueOf(skuId),
                String.valueOf(delta),
                JSON.toJSONString(payload),
                String.valueOf(now),
                String.valueOf(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS),
                String.valueOf(MAX_QUANTITY));
    }

    /**
     * 覆盖修改数量
     */
    private boolean setCacheQuantity(Long userId, Long skuId, int quantity) {
        DefaultRedisScript<Long> script = Singleton.get(CART_SET_QUANTITY_LUA, () -> buildScript(CART_SET_QUANTITY_LUA));
        Long result = redisTemplate.execute(script,
                Collections.singletonList(RedisKeyConstants.buildCartKey(userId)),
                String.valueOf(skuId),
                String.valueOf(quantity),
                String.valueOf(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS));
        return result > 0;
    }

    /**
     * 删除某个 SKU
     */
    private boolean deleteCacheItem(Long userId, Long skuId) {
        DefaultRedisScript<Long> script = Singleton.get(CART_DELETE_LUA, () -> buildScript(CART_DELETE_LUA));
        Long result = redisTemplate.execute(script,
                Collections.singletonList(RedisKeyConstants.buildCartKey(userId)),
                String.valueOf(skuId),
                String.valueOf(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS));
        return result > 0;
    }

    /**
     * 清空购物车
     */
    private void clearCache(Long userId) {
        redisTemplate.delete(RedisKeyConstants.buildCartKey(userId));
        // 打上「已加载」标记，避免 MQ 还没落库时又从数据库把旧数据回填回来
        markCacheLoaded(userId);
    }

    /**
     * 用数据库数据重建缓存
     */
    private List<CartItemCacheDTO> rebuildCacheFromDb(Long userId) {
        List<CartDO> cartDOS = cartDOMapper.selectByUserId(userId);
        if (CollUtil.isEmpty(cartDOS)) {
            markCacheLoaded(userId);
            return Collections.emptyList();
        }

        List<Long> skuIds = cartDOS.stream().map(CartDO::getSkuId).distinct().collect(Collectors.toList());
        Map<Long, CartSkuRspDTO> skuIdAndSkuMap = productRpcService.findCartSkuList(skuIds).stream()
                .collect(Collectors.toMap(CartSkuRspDTO::getSkuId, sku -> sku, (a, b) -> a));

        List<CartItemCacheDTO> items = new ArrayList<>(cartDOS.size());
        for (CartDO cartDO : cartDOS) {
            CartSkuRspDTO sku = skuIdAndSkuMap.get(cartDO.getSkuId());
            long addTime = Objects.nonNull(cartDO.getCreateTime())
                    ? cartDO.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    : System.currentTimeMillis();

            items.add(CartItemCacheDTO.builder()
                    .skuId(cartDO.getSkuId())
                    .spuId(Objects.nonNull(sku) ? sku.getSpuId() : cartDO.getSpuId())
                    .storeId(Objects.nonNull(sku) ? sku.getStoreId() : cartDO.getStoreId())
                    .quantity(cartDO.getQuantity())
                    .addTime(addTime)
                    .title(Objects.nonNull(sku) ? sku.getSpuTitle() : null)
                    .image(Objects.nonNull(sku) ? firstNotBlank(sku.getSkuImage(), sku.getMainImage()) : null)
                    .specText(Objects.nonNull(sku) ? sku.getSpecText() : null)
                    .price(Objects.nonNull(sku) ? sku.getPrice() : null)
                    .skuStatus(Objects.nonNull(sku) ? sku.getSkuStatus() : null)
                    .spuStatus(Objects.nonNull(sku) ? sku.getSpuStatus() : null)
                    .build());
        }

        String key = RedisKeyConstants.buildCartKey(userId);
        Set<ZSetOperations.TypedTuple<String>> tuples = new LinkedHashSet<>();
        for (CartItemCacheDTO item : items) {
            long score = Objects.isNull(item.getAddTime()) ? System.currentTimeMillis() : item.getAddTime();
            tuples.add(ZSetOperations.TypedTuple.of(JSON.toJSONString(item), (double) score));
        }
        redisTemplate.opsForZSet().add(key, tuples);
        markCacheLoaded(userId);

        log.info("==> 购物车缓存回源重建完成, userId: {}, size: {}", userId, items.size());
        return items;
    }

    /**
     * 是否已经从数据库加载过（含「清空」）
     */
    private boolean isCacheLoaded(Long userId) {
        return redisTemplate.hasKey(RedisKeyConstants.buildLoadedKey(userId));
    }

    private void markCacheLoaded(Long userId) {
        redisTemplate.opsForValue().set(RedisKeyConstants.buildLoadedKey(userId), "1",
                Duration.ofSeconds(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS));
    }

    /**
     * 读到购物车时给购物车 key 和标记 key 一起续期
     */
    private void renewCacheExpire(String cartKey, Long userId) {
        Duration expire = Duration.ofSeconds(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS);
        redisTemplate.expire(cartKey, expire);
        String loadedKey = RedisKeyConstants.buildLoadedKey(userId);
        if (redisTemplate.hasKey(loadedKey)) {
            redisTemplate.expire(loadedKey, expire);
        }
    }

    private CartItemCacheDTO parseCacheItem(String member) {
        if (StringUtils.isBlank(member)) {
            return null;
        }
        try {
            return JSON.parseObject(member, CartItemCacheDTO.class);
        } catch (Exception e) {
            log.error("==> 解析购物车缓存失败, member: {}", member, e);
            return null;
        }
    }

    private DefaultRedisScript<Long> buildScript(String path) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource(path)));
        script.setResultType(Long.class);
        return script;
    }

    // ==================== 其它 ====================

    /**
     * 商品被删除、下架时视为失效；已售罄仍展示但标记为不可购买
     */
    private boolean isInvalid(boolean deleted, Integer skuStatus, Integer spuStatus) {
        if (deleted || !Objects.equals(spuStatus, STATUS_ON_SALE)) {
            return true;
        }
        return !Objects.equals(skuStatus, STATUS_ON_SALE)
                && !Objects.equals(skuStatus, STATUS_SOLD_OUT);
    }

    private void checkQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new BusinessException(CartResultCodeEnum.QUANTITY_INVALID);
        }
    }

    private Long getCurrentUserId() {
        Long userId = LoginUserContextHolder.getUserId();
        if (Objects.isNull(userId)) {
            throw new BusinessException(CartResultCodeEnum.NOT_LOGIN);
        }
        return userId;
    }

    private String firstNotBlank(String first, String second) {
        return Objects.nonNull(first) && !first.isEmpty() ? first : second;
    }

    private FindCartRspVO emptyCart() {
        return FindCartRspVO.builder()
                .stores(Collections.emptyList())
                .totalQuantity(0)
                .totalPrice(BigDecimal.ZERO)
                .build();
    }
}
