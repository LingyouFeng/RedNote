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
import com.redshop.cart.model.dto.CartAttrCacheDTO;
import com.redshop.cart.model.dto.CartItemCacheDTO;
import com.redshop.cart.model.dto.CartItemInfoCacheDTO;
import com.redshop.cart.model.dto.CartOperateMqDTO;
import com.redshop.cart.model.vo.AddCartReqVO;
import com.redshop.cart.model.vo.CartItemRspVO;
import com.redshop.cart.model.vo.CartStoreGroupRspVO;
import com.redshop.cart.model.vo.DeleteCartReqVO;
import com.redshop.cart.model.vo.FindCartRspVO;
import com.redshop.cart.model.vo.UpdateCartQuantityReqVO;
import com.redshop.cart.model.vo.UpdateCartSkuReqVO;
import com.redshop.cart.mq.CartMqProducer;
import com.redshop.cart.rpc.ProductRpcService;
import com.redshop.cart.rpc.StoreRpcService;
import com.redshop.cart.service.CartService;
import com.redshop.product.api.dto.resp.CartSkuAttrDTO;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 购物车服务
 * <p>
 * Redis 结构（每个用户 4 个 key，均带 {userId} hash tag 保证同槽）：
 * <ul>
 *     <li>cart:{userId}:order  ZSet  member=skuId score=加购时间，只负责排序</li>
 *     <li>cart:{userId}:info   Hash  商品信息快照（标题/图/价/店铺），很少变</li>
 *     <li>cart:{userId}:attr   Hash  已选规格（attrId + attrValId），改规格时变</li>
 *     <li>cart:{userId}:qty    Hash  数量，最频繁变更，字段级更新</li>
 * </ul>
 * 写操作只改 Redis，之后发 MQ 异步把最终数量落库。
 *
 * @author Jason Feng
 * @since 2026-11-29 17:35
 */
@Slf4j
@Service
public class CartServiceImpl implements CartService {

    private static final String CART_ADD_LUA = "/lua/cart_add.lua";
    private static final String CART_SET_QUANTITY_LUA = "/lua/cart_set_quantity.lua";
    private static final String CART_DELETE_LUA = "/lua/cart_delete.lua";
    private static final String CART_CHANGE_SKU_LUA = "/lua/cart_change_sku.lua";

    /**
     * 单个 SKU 最多购买件数
     */
    private static final int MAX_QUANTITY = 99;

    /**
     * 商品状态：已上架
     */
    private static final int STATUS_ON_SALE = 2;

    /**
     * 商品状态：已售罄（购物车里仍可展示，标记为暂不可购买）
     */
    private static final int STATUS_SOLD_OUT = 4;

    /**
     * 未知店铺兜底名称
     */
    private static final String UNKNOWN_STORE_NAME = "未知店铺";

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

    // ==================== 对外接口 ====================

    @Override
    public Result<?> addCart(AddCartReqVO reqVO) {
        Long userId = getCurrentUserId();
        int quantity = Objects.isNull(reqVO.getQuantity()) ? 1 : reqVO.getQuantity();
        checkQuantity(quantity);

        CartSkuRspDTO sku = productRpcService.findCartSku(reqVO.getSkuId());
        checkSkuOnSale(sku);

        long now = System.currentTimeMillis();
        Long finalQuantity = addCacheItem(userId, sku, quantity, now);

        log.info("用户 {} 加入购物车, skuId: {}, 本次: {}, 最终: {}",
                userId, sku.getSkuId(), quantity, finalQuantity);

        sendUpsert(userId, sku.getSkuId(), sku.getSpuId(), sku.getStoreId(), finalQuantity.intValue());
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

        // 按店铺分组，店铺按 storeId 升序，店内按加购时间倒序
        Map<Long, CartStoreGroupRspVO> storeIdAndGroupMap = new TreeMap<>();
        int totalQuantity = 0;
        BigDecimal totalPrice = BigDecimal.ZERO;

        for (CartItemCacheDTO item : items) {
            CartSkuRspDTO live = skuIdAndSkuMap.get(item.getSkuId());

            String title = Objects.nonNull(live) ? live.getSpuTitle() : item.getTitle();
            String image = Objects.nonNull(live)
                    ? firstNotBlank(live.getSkuImage(), live.getMainImage()) : item.getImage();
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

        CartItemInfoCacheDTO info = getCacheItemInfo(userId, reqVO.getSkuId());
        if (Objects.isNull(info) || !setCacheQuantity(userId, reqVO.getSkuId(), quantity)) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }

        sendUpsert(userId, reqVO.getSkuId(), info.getSpuId(), info.getStoreId(), quantity);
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
                sendDelete(userId, skuId);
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

    @Override
    public Result<?> updateCartSku(UpdateCartSkuReqVO reqVO) {
        Long userId = getCurrentUserId();
        Long oldSkuId = reqVO.getSkuId();
        Long newSkuId = reqVO.getNewSkuId();
        if (Objects.equals(oldSkuId, newSkuId)) {
            return Result.success();
        }

        CartItemInfoCacheDTO oldInfo = getCacheItemInfo(userId, oldSkuId);
        if (Objects.isNull(oldInfo)) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }

        CartSkuRspDTO newSku = productRpcService.findCartSku(newSkuId);
        checkSkuOnSale(newSku);
        // 只能在同一 SPU 内换规格
        if (!Objects.equals(oldInfo.getSpuId(), newSku.getSpuId())) {
            throw new BusinessException(CartResultCodeEnum.SKU_NOT_SAME_SPU);
        }

        Long finalQuantity = changeCacheSku(userId, oldSkuId, newSku, System.currentTimeMillis());
        if (Objects.isNull(finalQuantity) || finalQuantity < 0) {
            throw new BusinessException(CartResultCodeEnum.CART_ITEM_NOT_EXIST);
        }

        log.info("用户 {} 修改购物车规格, {} -> {}, 数量: {}", userId, oldSkuId, newSkuId, finalQuantity);

        // 旧行删掉，新行按最终数量落库
        sendDelete(userId, oldSkuId);
        sendUpsert(userId, newSkuId, newSku.getSpuId(), newSku.getStoreId(), finalQuantity.intValue());
        return Result.success();
    }

    // ==================== Redis 读写 ====================

    /**
     * 读取购物车：缓存未命中时回源 DB 并回填
     */
    private List<CartItemCacheDTO> loadCart(Long userId) {
        List<CartItemCacheDTO> items = listCacheItems(userId);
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
     * 读 order ZSet 拿顺序，再按 skuId 一次性 HMGET info / attr / qty
     */
    private List<CartItemCacheDTO> listCacheItems(Long userId) {
        String orderKey = RedisKeyConstants.buildOrderKey(userId);
        Set<ZSetOperations.TypedTuple<String>> tuples
                = redisTemplate.opsForZSet().reverseRangeWithScores(orderKey, 0, -1);
        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }
        renewCacheExpire(userId);

        List<String> skuIds = tuples.stream()
                .map(ZSetOperations.TypedTuple::getValue)
                .collect(Collectors.toList());
        List<Object> infoValues = multiGetHash(RedisKeyConstants.buildInfoKey(userId), skuIds);
        List<Object> attrValues = multiGetHash(RedisKeyConstants.buildAttrKey(userId), skuIds);
        List<Object> qtyValues = multiGetHash(RedisKeyConstants.buildQtyKey(userId), skuIds);

        List<CartItemCacheDTO> items = new ArrayList<>(tuples.size());
        int index = 0;
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            String skuIdStr = tuple.getValue();
            CartItemInfoCacheDTO info = parseObject(valueAt(infoValues, index), CartItemInfoCacheDTO.class);
            List<CartAttrCacheDTO> attrs = parseList(valueAt(attrValues, index));

            items.add(CartItemCacheDTO.builder()
                    .skuId(Long.valueOf(skuIdStr))
                    .spuId(Objects.nonNull(info) ? info.getSpuId() : null)
                    .storeId(Objects.nonNull(info) ? info.getStoreId() : null)
                    .quantity(parseInt(valueAt(qtyValues, index)))
                    .addTime(Objects.isNull(tuple.getScore()) ? null : tuple.getScore().longValue())
                    .title(Objects.nonNull(info) ? info.getTitle() : null)
                    .image(Objects.nonNull(info) ? info.getImage() : null)
                    .specText(Objects.nonNull(info) ? info.getSpecText() : null)
                    .price(Objects.nonNull(info) ? info.getPrice() : null)
                    .skuStatus(Objects.nonNull(info) ? info.getSkuStatus() : null)
                    .spuStatus(Objects.nonNull(info) ? info.getSpuStatus() : null)
                    .attrs(attrs)
                    .build());
            index++;
        }
        return items;
    }

    /**
     * 批量 HMGET（StringRedisTemplate 的 HashOperations 泛型在部分版本是 Object，
     * 这里统一用原始类型规避版本差异，返回值仍按顺序对齐）
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List<Object> multiGetHash(String key, List<String> hashKeys) {
        HashOperations rawHashOps = redisTemplate.opsForHash();
        return rawHashOps.multiGet(key, hashKeys);
    }

    /**
     * 商品信息（info Hash）单独读取，批量查商品失败时也能降级
     */
    private CartItemInfoCacheDTO getCacheItemInfo(Long userId, Long skuId) {
        Object value = redisTemplate.opsForHash().get(RedisKeyConstants.buildInfoKey(userId), String.valueOf(skuId));
        return parseObject(value, CartItemInfoCacheDTO.class);
    }


    /**
     * 加入购物车（数量累加），返回最终数量
     */
    private Long addCacheItem(Long userId, CartSkuRspDTO sku, int quantity, long now) {
        DefaultRedisScript<Long> script = Singleton.get(CART_ADD_LUA, () -> buildScript(CART_ADD_LUA));
        Long finalQuantity = redisTemplate.execute(script,
                buildCartKeys(userId),
                String.valueOf(sku.getSkuId()),
                String.valueOf(quantity),
                JSON.toJSONString(toInfoCacheDTO(sku)),
                JSON.toJSONString(toAttrCacheDTOs(sku)),
                String.valueOf(now),
                String.valueOf(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS),
                String.valueOf(MAX_QUANTITY));
        return Objects.isNull(finalQuantity) ? (long) quantity : finalQuantity;
    }

    /**
     * 覆盖修改数量（只动 qty 这一个 Hash 的单个字段）
     */
    private boolean setCacheQuantity(Long userId, Long skuId, int quantity) {
        DefaultRedisScript<Long> script = Singleton.get(CART_SET_QUANTITY_LUA, () -> buildScript(CART_SET_QUANTITY_LUA));
        Long result = redisTemplate.execute(script,
                Collections.singletonList(RedisKeyConstants.buildQtyKey(userId)),
                String.valueOf(skuId),
                String.valueOf(quantity),
                String.valueOf(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS));
        return Objects.nonNull(result) && result > 0;
    }

    private boolean deleteCacheItem(Long userId, Long skuId) {
        DefaultRedisScript<Long> script = Singleton.get(CART_DELETE_LUA, () -> buildScript(CART_DELETE_LUA));
        Long result = redisTemplate.execute(script, buildCartKeys(userId), String.valueOf(skuId));
        return Objects.nonNull(result) && result > 0;
    }

    /**
     * 改规格：同 SPU 内换 SKU，保留原数量与加购时间
     */
    private Long changeCacheSku(Long userId, Long oldSkuId, CartSkuRspDTO newSku, long now) {
        DefaultRedisScript<Long> script = Singleton.get(CART_CHANGE_SKU_LUA, () -> buildScript(CART_CHANGE_SKU_LUA));
        return redisTemplate.execute(script,
                buildCartKeys(userId),
                String.valueOf(oldSkuId),
                String.valueOf(newSku.getSkuId()),
                JSON.toJSONString(toInfoCacheDTO(newSku)),
                JSON.toJSONString(toAttrCacheDTOs(newSku)),
                String.valueOf(now),
                String.valueOf(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS),
                String.valueOf(MAX_QUANTITY));
    }

    private void clearCache(Long userId) {
        redisTemplate.delete(buildCartKeys(userId));
        markCacheLoaded(userId);
    }

    /**
     * 从 DB 回源重建缓存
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

            CartItemInfoCacheDTO info = Objects.nonNull(sku)
                    ? toInfoCacheDTO(sku)
                    : CartItemInfoCacheDTO.builder()
                    .spuId(cartDO.getSpuId())
                    .storeId(cartDO.getStoreId())
                    .build();

            items.add(CartItemCacheDTO.builder()
                    .skuId(cartDO.getSkuId())
                    .spuId(info.getSpuId())
                    .storeId(info.getStoreId())
                    .quantity(cartDO.getQuantity())
                    .addTime(addTime)
                    .title(info.getTitle())
                    .image(info.getImage())
                    .specText(info.getSpecText())
                    .price(info.getPrice())
                    .skuStatus(info.getSkuStatus())
                    .spuStatus(info.getSpuStatus())
                    .attrs(Objects.nonNull(sku) ? toAttrCacheDTOs(sku) : Collections.emptyList())
                    .build());
        }

        // 重建时一次性写入 4 个结构
        items.forEach(item -> {
            String skuId = String.valueOf(item.getSkuId());
            CartItemInfoCacheDTO info = CartItemInfoCacheDTO.builder()
                    .spuId(item.getSpuId())
                    .storeId(item.getStoreId())
                    .title(item.getTitle())
                    .image(item.getImage())
                    .specText(item.getSpecText())
                    .price(item.getPrice())
                    .skuStatus(item.getSkuStatus())
                    .spuStatus(item.getSpuStatus())
                    .build();
            redisTemplate.opsForHash().put(RedisKeyConstants.buildInfoKey(userId), skuId, JSON.toJSONString(info));
            redisTemplate.opsForHash().put(RedisKeyConstants.buildAttrKey(userId), skuId,
                    JSON.toJSONString(item.getAttrs()));
            redisTemplate.opsForHash().put(RedisKeyConstants.buildQtyKey(userId), skuId,
                    String.valueOf(item.getQuantity()));
            redisTemplate.opsForZSet().add(RedisKeyConstants.buildOrderKey(userId), skuId,
                    Objects.isNull(item.getAddTime()) ? System.currentTimeMillis() : item.getAddTime());
        });
        renewCacheExpire(userId);
        markCacheLoaded(userId);

        log.info("==> 购物车缓存回源重建完成, userId: {}, size: {}", userId, items.size());
        return items;
    }

    private boolean isCacheLoaded(Long userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(RedisKeyConstants.buildLoadedKey(userId)));
    }

    private void markCacheLoaded(Long userId) {
        redisTemplate.opsForValue().set(RedisKeyConstants.buildLoadedKey(userId), "1",
                Duration.ofSeconds(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS));
    }

    /**
     * 读购物车时给 4 个 key + 标记一起续期
     */
    private void renewCacheExpire(Long userId) {
        Duration expire = Duration.ofSeconds(RedisKeyConstants.CART_CACHE_EXPIRE_SECONDS);
        redisTemplate.expire(RedisKeyConstants.buildOrderKey(userId), expire);
        redisTemplate.expire(RedisKeyConstants.buildInfoKey(userId), expire);
        redisTemplate.expire(RedisKeyConstants.buildAttrKey(userId), expire);
        redisTemplate.expire(RedisKeyConstants.buildQtyKey(userId), expire);
        if (isCacheLoaded(userId)) {
            redisTemplate.expire(RedisKeyConstants.buildLoadedKey(userId), expire);
        }
    }

    private List<String> buildCartKeys(Long userId) {
        return List.of(
                RedisKeyConstants.buildOrderKey(userId),
                RedisKeyConstants.buildInfoKey(userId),
                RedisKeyConstants.buildAttrKey(userId),
                RedisKeyConstants.buildQtyKey(userId));
    }

    // ==================== MQ ====================

    private void sendUpsert(Long userId, Long skuId, Long spuId, Long storeId, int quantity) {
        cartMqProducer.send(CartOperateMqDTO.builder()
                .userId(userId)
                .operateType(CartOperateTypeEnum.UPSERT.getCode())
                .skuId(skuId)
                .spuId(spuId)
                .storeId(storeId)
                .quantity(quantity)
                .opTime(System.currentTimeMillis())
                .build());
    }

    private void sendDelete(Long userId, Long skuId) {
        cartMqProducer.send(CartOperateMqDTO.builder()
                .userId(userId)
                .operateType(CartOperateTypeEnum.DELETE.getCode())
                .skuId(skuId)
                .opTime(System.currentTimeMillis())
                .build());
    }

    // ==================== 转换 / 工具 ====================

    private CartItemInfoCacheDTO toInfoCacheDTO(CartSkuRspDTO sku) {
        return CartItemInfoCacheDTO.builder()
                .spuId(sku.getSpuId())
                .storeId(sku.getStoreId())
                .title(sku.getSpuTitle())
                .image(firstNotBlank(sku.getSkuImage(), sku.getMainImage()))
                .specText(sku.getSpecText())
                .price(sku.getPrice())
                .skuStatus(sku.getSkuStatus())
                .spuStatus(sku.getSpuStatus())
                .build();
    }

    private List<CartAttrCacheDTO> toAttrCacheDTOs(CartSkuRspDTO sku) {
        if (CollUtil.isEmpty(sku.getAttrs())) {
            return Collections.emptyList();
        }
        return sku.getAttrs().stream()
                .map(attr -> CartAttrCacheDTO.builder()
                        .attrId(attr.getAttrId())
                        .attrValId(attr.getAttrValId())
                        .build())
                .collect(Collectors.toList());
    }


    /**
     * 商品必须存在且已上架
     */
    private void checkSkuOnSale(CartSkuRspDTO sku) {
        if (Objects.isNull(sku) || Boolean.TRUE.equals(sku.getSkuDeleted())
                || Boolean.TRUE.equals(sku.getSpuDeleted())) {
            throw new BusinessException(CartResultCodeEnum.SKU_NOT_EXIST);
        }
        if (!Objects.equals(sku.getSkuStatus(), STATUS_ON_SALE)
                || !Objects.equals(sku.getSpuStatus(), STATUS_ON_SALE)) {
            throw new BusinessException(CartResultCodeEnum.SKU_OFF_SALE);
        }
    }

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

    private Object valueAt(List<Object> values, int index) {
        return Objects.isNull(values) || index >= values.size() ? null : values.get(index);
    }

    private Integer parseInt(Object value) {
        if (Objects.isNull(value)) {
            return 0;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private <T> T parseObject(Object value, Class<T> clazz) {
        if (Objects.isNull(value) || StringUtils.isBlank(String.valueOf(value))) {
            return null;
        }
        try {
            return JSON.parseObject(String.valueOf(value), clazz);
        } catch (Exception e) {
            log.error("==> 解析购物车缓存失败, value: {}", value, e);
            return null;
        }
    }

    private List<CartAttrCacheDTO> parseList(Object value) {
        if (Objects.isNull(value) || StringUtils.isBlank(String.valueOf(value))) {
            return Collections.emptyList();
        }
        try {
            List<CartAttrCacheDTO> list = JSON.parseArray(String.valueOf(value), CartAttrCacheDTO.class);
            return Objects.isNull(list) ? Collections.emptyList() : list;
        } catch (Exception e) {
            log.error("==> 解析购物车规格缓存失败, value: {}", value, e);
            return Collections.emptyList();
        }
    }

    private DefaultRedisScript<Long> buildScript(String path) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource(path)));
        script.setResultType(Long.class);
        return script;
    }

    private FindCartRspVO emptyCart() {
        return FindCartRspVO.builder()
                .stores(Collections.emptyList())
                .totalQuantity(0)
                .totalPrice(BigDecimal.ZERO)
                .build();
    }
}
