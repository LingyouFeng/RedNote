package com.redshop.product.biz.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Singleton;
import com.alibaba.fastjson.JSON;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.product.api.dto.req.FindCartSkuListReqDTO;
import com.redshop.product.api.dto.req.FindStoreProductPageListReqDTO;
import com.redshop.product.api.dto.resp.CartSkuAttrDTO;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.product.api.dto.resp.FindStoreProductItemRspDTO;
import com.redshop.product.api.dto.resp.FindStoreProductPageRspDTO;
import com.redshop.product.biz.constant.MQConstants;
import com.redshop.product.biz.constant.RedisKeyConstants;
import com.redshop.product.biz.domain.dataobject.ProductBrandDO;
import com.redshop.product.biz.domain.dataobject.ProductCategoryDO;
import com.redshop.product.biz.domain.dataobject.ProductParamDO;
import com.redshop.product.biz.domain.dataobject.ProductSkuDO;
import com.redshop.product.biz.domain.dataobject.ProductSkuSpecDO;
import com.redshop.product.biz.domain.dataobject.ProductSpecDO;
import com.redshop.product.biz.domain.dataobject.ProductSpuDO;
import com.redshop.product.biz.domain.dataobject.ProductSpuPriceDO;
import com.redshop.product.biz.domain.mapper.ProductAttributeDOMapper;
import com.redshop.product.biz.domain.mapper.ProductBrandDOMapper;
import com.redshop.product.biz.domain.mapper.ProductCategoryDOMapper;
import com.redshop.product.biz.domain.mapper.ProductSkuDOMapper;
import com.redshop.product.biz.domain.mapper.ProductSpuDOMapper;
import com.redshop.product.biz.enums.ProductResultCodeEnum;
import com.redshop.product.biz.enums.ProductStatusEnum;
import com.redshop.product.biz.model.dto.UpdateProductCategoryMqDTO;
import com.redshop.product.biz.model.vo.FindProductCategoryRspVO;
import com.redshop.product.biz.model.vo.FindProductDetailReqVO;
import com.redshop.product.biz.model.vo.FindProductDetailRspVO;
import com.redshop.product.biz.model.vo.FindProductPageListReqVO;
import com.redshop.product.biz.model.vo.FindProductPageListRspVO;
import com.redshop.product.biz.model.vo.FindSkuSpecReqVO;
import com.redshop.product.biz.model.vo.FindSkuSpecRspVO;
import com.redshop.product.biz.model.vo.ProductParamGroupRspVO;
import com.redshop.product.biz.model.vo.ProductParamRspVO;
import com.redshop.product.biz.model.vo.ProductSkuRspVO;
import com.redshop.product.biz.model.vo.ProductSkuSpecRspVO;
import com.redshop.product.biz.model.vo.ProductSpecRspVO;
import com.redshop.product.biz.model.vo.ProductSpecValueRspVO;
import com.redshop.product.biz.model.vo.UpdateProductCategoryReqVO;
import com.redshop.product.biz.rpc.StoreRpcService;
import com.redshop.product.biz.service.ProductService;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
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

import java.math.BigDecimal;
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
    @Resource
    private ProductSpuDOMapper spuDOMapper;
    @Resource
    private ProductSkuDOMapper skuDOMapper;
    @Resource
    private ProductBrandDOMapper brandDOMapper;
    @Resource
    private ProductAttributeDOMapper attributeDOMapper;
    @Resource
    private StoreRpcService storeRpcService;

    /**
     * 商品推荐列表每页展示的数据量
     */
    private static final long PRODUCT_PAGE_SIZE = 10;

    /**
     * 商品分类路径的最大层级，避免异常数据导致死循环
     */
    private static final int MAX_CATEGORY_LEVEL = 3;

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

    /**
     * 接口：分页查询商品推荐列表
     * <p>
     * 为了快速完成前后端联调，当前直接从数据库按主键升序返回，不做推荐排序，后续可改为 ES / 推荐服务。
     */
    @Override
    public PageResult<FindProductPageListRspVO> findRecommendProductList(FindProductPageListReqVO reqVO) {
        Long categoryId = reqVO.getCategoryId();
        int pageNo = Objects.isNull(reqVO.getPageNo()) ? 1 : reqVO.getPageNo();

        // 分类筛选：支持一级/二级分类，展开为其下所有子分类 ID
        List<Long> categoryIds = null;
        if (Objects.nonNull(categoryId) && categoryId > 0) {
            categoryIds = listCategoryIdsWithChildren(categoryId);
        }

        int totalCount = spuDOMapper.selectTotalCount(categoryIds);
        if (totalCount == 0) {
            return PageResult.success(Collections.emptyList(), pageNo, 0, PRODUCT_PAGE_SIZE);
        }

        long offset = PageResult.getOffset(pageNo, PRODUCT_PAGE_SIZE);
        List<ProductSpuDO> spuDOS = spuDOMapper.selectPageList(categoryIds, offset, PRODUCT_PAGE_SIZE);
        if (CollUtil.isEmpty(spuDOS)) {
            // 页码超出总页数：返回空列表，但总数依然是真实值
            return PageResult.success(Collections.emptyList(), pageNo, totalCount, PRODUCT_PAGE_SIZE);
        }

        // 批量聚合价格区间，避免逐条查询
        List<Long> spuIds = spuDOS.stream().map(ProductSpuDO::getId).collect(Collectors.toList());
        Map<Long, ProductSpuPriceDO> spuIdAndPriceMap = skuDOMapper.selectPriceRangeBySpuIds(spuIds).stream()
                .collect(Collectors.toMap(ProductSpuPriceDO::getSpuId, priceDO -> priceDO));

        // 批量查询品牌
        List<Long> brandIds = spuDOS.stream()
                .map(ProductSpuDO::getBrandId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, ProductBrandDO> brandIdAndDOMap = CollUtil.isEmpty(brandIds) ? Collections.emptyMap()
                : brandDOMapper.selectByIds(brandIds).stream()
                .collect(Collectors.toMap(ProductBrandDO::getId, brandDO -> brandDO));

        // RPC: 批量查询商家店铺信息（列表卡片只需要店铺名和 logo）
        List<Long> storeIds = spuDOS.stream()
                .map(ProductSpuDO::getStoreId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, FindStoreRspDTO> storeIdAndStoreMap = CollUtil.isEmpty(storeIds) ? Collections.emptyMap()
                : storeRpcService.findByIds(storeIds).stream()
                .collect(Collectors.toMap(FindStoreRspDTO::getId, storeDTO -> storeDTO));

        List<FindProductPageListRspVO> productRspVOS = new ArrayList<>(spuDOS.size());
        for (ProductSpuDO spuDO : spuDOS) {
            ProductSpuPriceDO priceDO = spuIdAndPriceMap.get(spuDO.getId());
            ProductBrandDO brandDO = Objects.isNull(spuDO.getBrandId()) ? null : brandIdAndDOMap.get(spuDO.getBrandId());
            FindStoreRspDTO storeDTO = Objects.isNull(spuDO.getStoreId()) ? null : storeIdAndStoreMap.get(spuDO.getStoreId());

            productRspVOS.add(FindProductPageListRspVO.builder()
                    .spuId(spuDO.getId())
                    .title(spuDO.getTitle())
                    .mainImage(spuDO.getMainImage())
                    .price(Objects.nonNull(priceDO) ? priceDO.getMinPrice() : null)
                    .maxPrice(Objects.nonNull(priceDO) ? priceDO.getMaxPrice() : null)
                    .brandName(Objects.nonNull(brandDO) ? brandDO.getBrandName() : null)
                    .storeId(Objects.nonNull(storeDTO) ? storeDTO.getId() : spuDO.getStoreId())
                    .storeName(Objects.nonNull(storeDTO) ? storeDTO.getStoreName() : null)
                    .storeLogo(Objects.nonNull(storeDTO) ? storeDTO.getStoreLogo() : null)
                    .build());
        }

        return PageResult.success(productRspVOS, pageNo, totalCount, PRODUCT_PAGE_SIZE);
    }

    /**
     * 接口：查询商品详情
     */
    @Override
    public Result<FindProductDetailRspVO> findProductDetail(FindProductDetailReqVO reqVO) {
        Long spuId = reqVO.getSpuId();

        ProductSpuDO spuDO = spuDOMapper.selectByPrimaryKey(spuId);
        if (Objects.isNull(spuDO) || Boolean.TRUE.equals(spuDO.getIsDeleted())) {
            throw new BusinessException(ProductResultCodeEnum.PRODUCT_NOT_EXIST);
        }
        if (!ProductStatusEnum.ON_SALE.getCode().equals(spuDO.getStatus())) {
            throw new BusinessException(ProductResultCodeEnum.PRODUCT_OFF_SALE);
        }

        // 1. SKU 列表（已上架 + 已售罄）
        List<ProductSkuDO> skuDOS = skuDOMapper.selectBySpuId(spuId);
        // 2. 每个 SKU 的规格组合
        Map<Long, List<ProductSkuSpecRspVO>> skuIdAndSpecsMap = attributeDOMapper.selectSkuSpecsBySpuId(spuId).stream()
                .collect(Collectors.groupingBy(ProductSkuSpecDO::getSkuId,
                        Collectors.mapping(this::toSkuSpecRspVO, Collectors.toList())));

        List<ProductSkuRspVO> skuRspVOS = new ArrayList<>(skuDOS.size());
        BigDecimal price = null;
        BigDecimal maxPrice = null;
        for (ProductSkuDO skuDO : skuDOS) {
            BigDecimal skuPrice = skuDO.getPrice();
            if (Objects.nonNull(skuPrice)) {
                if (Objects.isNull(price) || skuPrice.compareTo(price) < 0) {
                    price = skuPrice;
                }
                if (Objects.isNull(maxPrice) || skuPrice.compareTo(maxPrice) > 0) {
                    maxPrice = skuPrice;
                }
            }

            skuRspVOS.add(ProductSkuRspVO.builder()
                    .skuId(skuDO.getId())
                    .skuCode(skuDO.getSkuCode())
                    .price(skuPrice)
                    .image(skuDO.getImage())
                    .weight(skuDO.getWeight())
                    .status(skuDO.getStatus())
                    .specs(skuIdAndSpecsMap.getOrDefault(skuDO.getId(), Collections.emptyList()))
                    .build());
        }

        // 3. 规格维度、商品参数
        List<ProductSpecRspVO> specs = buildSpecs(attributeDOMapper.selectSpecsBySpuId(spuId));
        List<ProductParamGroupRspVO> params = buildParamGroups(attributeDOMapper.selectParamsBySpuId(spuId));

        // 4. 品牌、分类
        ProductBrandDO brandDO = Objects.isNull(spuDO.getBrandId()) ? null : brandDOMapper.selectByPrimaryKey(spuDO.getBrandId());
        ProductCategoryDO categoryDO = categoryDOMapper.selectByPrimaryKey(spuDO.getCategoryId());
        // RPC: 商家店铺信息（详情页展示完整店铺信息）
        FindStoreRspDTO storeDTO = storeRpcService.findById(spuDO.getStoreId());

        FindProductDetailRspVO detailRspVO = FindProductDetailRspVO.builder()
                .spuId(spuDO.getId())
                .spuCode(spuDO.getSpuCode())
                .title(spuDO.getTitle())
                .subTitle(spuDO.getSubTitle())
                .categoryId(spuDO.getCategoryId())
                .categoryName(Objects.nonNull(categoryDO) ? categoryDO.getName() : null)
                .categoryPath(buildCategoryPath(spuDO.getCategoryId()))
                .brandId(spuDO.getBrandId())
                .brandName(Objects.nonNull(brandDO) ? brandDO.getBrandName() : null)
                .brandLogo(Objects.nonNull(brandDO) ? brandDO.getBrandLogo() : null)
                .mainImage(spuDO.getMainImage())
                .carouselImages(splitImages(spuDO.getCarouselImages()))
                .detailImages(splitImages(spuDO.getDetailImages()))
                .price(price)
                .maxPrice(maxPrice)
                .status(spuDO.getStatus())
                .specs(specs)
                .params(params)
                .skus(skuRspVOS)
                .storeId(Objects.nonNull(storeDTO) ? storeDTO.getId() : spuDO.getStoreId())
                .storeName(Objects.nonNull(storeDTO) ? storeDTO.getStoreName() : null)
                .storeLogo(Objects.nonNull(storeDTO) ? storeDTO.getStoreLogo() : null)
                .storeDesc(Objects.nonNull(storeDTO) ? storeDTO.getStoreDesc() : null)
                .storeType(Objects.nonNull(storeDTO) ? storeDTO.getStoreType() : null)
                .storeFansCount(Objects.nonNull(storeDTO) ? storeDTO.getFansCount() : null)
                .storeProductCount(Objects.nonNull(storeDTO) ? storeDTO.getProductCount() : null)
                .storeRating(Objects.nonNull(storeDTO) ? storeDTO.getRating() : null)
                .storeLocation(Objects.nonNull(storeDTO) ? storeDTO.getLocation() : null)
                .build();

        return Result.success(detailRspVO);
    }

    /**
     * 接口：分页查询某个商家店铺下的商品（供商家服务 RPC 调用）
     */
    @Override
    public Result<FindStoreProductPageRspDTO> findStoreProductList(FindStoreProductPageListReqDTO reqDTO) {
        Long storeId = reqDTO.getStoreId();
        int pageNo = Objects.isNull(reqDTO.getPageNo()) || reqDTO.getPageNo() < 1 ? 1 : reqDTO.getPageNo();
        int pageSize = Objects.isNull(reqDTO.getPageSize()) || reqDTO.getPageSize() < 1
                ? (int) PRODUCT_PAGE_SIZE : reqDTO.getPageSize();

        int totalCount = spuDOMapper.selectTotalCountByStoreId(storeId);
        if (totalCount == 0) {
            return Result.success(buildStoreProductPage(pageNo, pageSize, 0, Collections.emptyList()));
        }

        long offset = PageResult.getOffset(pageNo, pageSize);
        List<ProductSpuDO> spuDOS = spuDOMapper.selectPageListByStoreId(storeId, offset, pageSize);
        if (CollUtil.isEmpty(spuDOS)) {
            // 页码超出总页数：返回空列表，但总数依然是真实值
            return Result.success(buildStoreProductPage(pageNo, pageSize, totalCount, Collections.emptyList()));
        }

        List<Long> spuIds = spuDOS.stream().map(ProductSpuDO::getId).collect(Collectors.toList());
        Map<Long, ProductSpuPriceDO> spuIdAndPriceMap = skuDOMapper.selectPriceRangeBySpuIds(spuIds).stream()
                .collect(Collectors.toMap(ProductSpuPriceDO::getSpuId, priceDO -> priceDO));

        List<FindStoreProductItemRspDTO> items = new ArrayList<>(spuDOS.size());
        for (ProductSpuDO spuDO : spuDOS) {
            ProductSpuPriceDO priceDO = spuIdAndPriceMap.get(spuDO.getId());
            items.add(FindStoreProductItemRspDTO.builder()
                    .spuId(spuDO.getId())
                    .title(spuDO.getTitle())
                    .mainImage(spuDO.getMainImage())
                    .price(Objects.nonNull(priceDO) ? priceDO.getMinPrice() : null)
                    .maxPrice(Objects.nonNull(priceDO) ? priceDO.getMaxPrice() : null)
                    .build());
        }

        return Result.success(buildStoreProductPage(pageNo, pageSize, totalCount, items));
    }

    private FindStoreProductPageRspDTO buildStoreProductPage(int pageNo, int pageSize, long totalCount,
                                                              List<FindStoreProductItemRspDTO> list) {
        return FindStoreProductPageRspDTO.builder()
                .pageNo(pageNo)
                .pageSize(pageSize)
                .totalCount(totalCount)
                .totalPage(PageResult.getTotalPage(totalCount, pageSize))
                .list(list)
                .build();
    }

    /**
     * 接口：根据 SKU ID 集合批量查询商品信息（供购物车服务 RPC 调用）
     * <p>
     * 不按状态/删除过滤，由购物车自行判断是否失效。
     */
    @Override
    public Result<List<CartSkuRspDTO>> findCartSkuList(FindCartSkuListReqDTO reqDTO) {
        if (Objects.isNull(reqDTO) || CollUtil.isEmpty(reqDTO.getSkuIds())) {
            return Result.success(Collections.emptyList());
        }

        List<Long> skuIds = reqDTO.getSkuIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(skuIds)) {
            return Result.success(Collections.emptyList());
        }

        List<ProductSkuDO> skuDOS = skuDOMapper.selectBySkuIds(skuIds);
        if (CollUtil.isEmpty(skuDOS)) {
            return Result.success(Collections.emptyList());
        }

        List<Long> spuIds = skuDOS.stream()
                .map(ProductSkuDO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, ProductSpuDO> spuIdAndDOMap = CollUtil.isEmpty(spuIds) ? Collections.emptyMap()
                : spuDOMapper.selectByIds(spuIds).stream()
                .collect(Collectors.toMap(ProductSpuDO::getId, spuDO -> spuDO));

        Map<Long, List<ProductSkuSpecDO>> skuIdAndSpecsMap = attributeDOMapper.selectSkuSpecsBySkuIds(skuIds).stream()
                .collect(Collectors.groupingBy(ProductSkuSpecDO::getSkuId));

        List<CartSkuRspDTO> cartSkuRspDTOS = new ArrayList<>(skuDOS.size());
        for (ProductSkuDO skuDO : skuDOS) {
            ProductSpuDO spuDO = spuIdAndDOMap.get(skuDO.getSpuId());
            List<ProductSkuSpecDO> skuSpecDOS = skuIdAndSpecsMap.getOrDefault(skuDO.getId(), Collections.emptyList());
            String specText = skuSpecDOS.stream()
                    .map(specDO -> specDO.getAttrName() + ":" + specDO.getAttrVal())
                    .collect(Collectors.joining(" / "));

            cartSkuRspDTOS.add(CartSkuRspDTO.builder()
                    .skuId(skuDO.getId())
                    .spuId(skuDO.getSpuId())
                    .storeId(Objects.nonNull(spuDO) ? spuDO.getStoreId() : null)
                    .skuCode(skuDO.getSkuCode())
                    .skuImage(skuDO.getImage())
                    .price(skuDO.getPrice())
                    .skuStatus(skuDO.getStatus())
                    .skuDeleted(skuDO.getIsDeleted())
                    .spuTitle(Objects.nonNull(spuDO) ? spuDO.getTitle() : null)
                    .mainImage(Objects.nonNull(spuDO) ? spuDO.getMainImage() : null)
                    .spuStatus(Objects.nonNull(spuDO) ? spuDO.getStatus() : null)
                    .spuDeleted(Objects.nonNull(spuDO) ? spuDO.getIsDeleted() : null)
                    .specText(specText)
                    .attrs(skuSpecDOS.stream()
                            .map(specDO -> CartSkuAttrDTO.builder()
                                    .attrId(specDO.getAttrId())
                                    .attrName(specDO.getAttrName())
                                    .attrValId(specDO.getAttrValId())
                                    .attrVal(specDO.getAttrVal())
                                    .build())
                            .collect(Collectors.toList()))
                    .build());
        }

        return Result.success(cartSkuRspDTOS);
    }

    /**
     * 接口：根据 SKU ID 查询规格矩阵（供购物车改规格弹窗 RPC 调用）
     */
    @Override
    public Result<FindSkuSpecRspVO> findSkuSpec(FindSkuSpecReqVO reqVO) {
        Long skuId = Objects.isNull(reqVO) ? null : reqVO.getSkuId();
        if (Objects.isNull(skuId)) {
            return Result.success(null);
        }

        List<ProductSkuDO> skuDOS = skuDOMapper.selectBySkuIds(Collections.singletonList(skuId));
        if (CollUtil.isEmpty(skuDOS)) {
            return Result.success(null);
        }
        ProductSkuDO skuDO = skuDOS.get(0);
        Long spuId = skuDO.getSpuId();

        ProductSpuDO spuDO = spuDOMapper.selectByIds(Collections.singletonList(spuId)).stream()
                .findFirst()
                .orElse(null);

        // 规格维度（销售属性）
        List<FindSkuSpecRspVO.SpecGroup> specs = buildSpecGroups(attributeDOMapper.selectSpecsBySpuId(spuId));

        // 该 SPU 下全部可售 SKU 及其规格组合
        List<ProductSkuDO> allSkuDOS = skuDOMapper.selectBySpuId(spuId);
        Map<Long, List<ProductSkuSpecDO>> skuIdAndSpecsMap = attributeDOMapper.selectSkuSpecsBySpuId(spuId).stream()
                .collect(Collectors.groupingBy(ProductSkuSpecDO::getSkuId));

        List<FindSkuSpecRspVO.SkuOption> skuOptions = allSkuDOS.stream()
                .map(item -> FindSkuSpecRspVO.SkuOption.builder()
                        .skuId(item.getId())
                        .price(item.getPrice())
                        .image(item.getImage())
                        .status(item.getStatus())
                        .attrValIds(attrValIds(skuIdAndSpecsMap.get(item.getId())))
                        .build())
                .collect(Collectors.toList());

        return Result.success(FindSkuSpecRspVO.builder()
                .skuId(skuId)
                .spuId(spuId)
                .title(Objects.nonNull(spuDO) ? spuDO.getTitle() : null)
                .image(firstNotBlank(skuDO.getImage(), Objects.nonNull(spuDO) ? spuDO.getMainImage() : null))
                .price(skuDO.getPrice())
                .skuStatus(skuDO.getStatus())
                .spuStatus(Objects.nonNull(spuDO) ? spuDO.getStatus() : null)
                .selectedAttrValIds(attrValIds(skuIdAndSpecsMap.get(skuId)))
                .specs(specs)
                .skus(skuOptions)
                .build());
    }

    private List<Long> attrValIds(List<ProductSkuSpecDO> skuSpecDOS) {
        if (CollUtil.isEmpty(skuSpecDOS)) {
            return Collections.emptyList();
        }
        return skuSpecDOS.stream()
                .map(ProductSkuSpecDO::getAttrValId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<FindSkuSpecRspVO.SpecGroup> buildSpecGroups(List<ProductSpecDO> specDOS) {
        return buildSpecs(specDOS).stream()
                .map(spec -> FindSkuSpecRspVO.SpecGroup.builder()
                        .attrId(spec.getAttrId())
                        .attrName(spec.getAttrName())
                        .values(spec.getValues().stream()
                                .map(value -> FindSkuSpecRspVO.SpecValue.builder()
                                        .attrValId(value.getAttrValId())
                                        .value(value.getValue())
                                        .build())
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());
    }

    private String firstNotBlank(String first, String second) {
        return Objects.nonNull(first) && !first.isEmpty() ? first : second;
    }



    /**
     * 广度优先展开分类及其所有子分类 ID
     */
    private List<Long> listCategoryIdsWithChildren(Long categoryId) {
        List<ProductCategoryDO> all = categoryDOMapper.selectAll();
        Map<Long, List<ProductCategoryDO>> parentIdAndChildrenMap = all.stream()
                .collect(Collectors.groupingBy(ProductCategoryDO::getParentId));

        List<Long> categoryIds = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(categoryId);
        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            categoryIds.add(currentId);
            for (ProductCategoryDO child : parentIdAndChildrenMap.getOrDefault(currentId, Collections.emptyList())) {
                queue.add(child.getId());
            }
        }
        return categoryIds;
    }

    /**
     * 规格维度分组：一个属性（如颜色）对应一组可选值
     */
    private List<ProductSpecRspVO> buildSpecs(List<ProductSpecDO> specDOS) {
        Map<Long, ProductSpecRspVO> attrIdAndSpecMap = new LinkedHashMap<>();
        Map<Long, Set<Long>> attrIdAndValIdsMap = new HashMap<>();
        for (ProductSpecDO specDO : specDOS) {
            ProductSpecRspVO specRspVO = attrIdAndSpecMap.computeIfAbsent(specDO.getAttrId(), attrId ->
                    ProductSpecRspVO.builder()
                            .attrId(attrId)
                            .attrName(specDO.getAttrName())
                            .values(new ArrayList<>())
                            .build());

            // 同一个属性值只保留一次
            boolean isNewValue = attrIdAndValIdsMap
                    .computeIfAbsent(specDO.getAttrId(), attrId -> new HashSet<>())
                    .add(specDO.getAttrValId());
            if (isNewValue) {
                specRspVO.getValues().add(ProductSpecValueRspVO.builder()
                        .attrValId(specDO.getAttrValId())
                        .value(specDO.getAttrVal())
                        .build());
            }
        }
        return new ArrayList<>(attrIdAndSpecMap.values());
    }

    /**
     * 商品参数按属性组分组
     */
    private List<ProductParamGroupRspVO> buildParamGroups(List<ProductParamDO> paramDOS) {
        Map<Long, ProductParamGroupRspVO> groupIdAndGroupMap = new LinkedHashMap<>();
        for (ProductParamDO paramDO : paramDOS) {
            ProductParamGroupRspVO groupRspVO = groupIdAndGroupMap.computeIfAbsent(paramDO.getGroupId(), groupId ->
                    ProductParamGroupRspVO.builder()
                            .groupId(groupId)
                            .groupName(paramDO.getGroupName())
                            .params(new ArrayList<>())
                            .build());
            groupRspVO.getParams().add(ProductParamRspVO.builder()
                    .attrId(paramDO.getAttrId())
                    .attrName(paramDO.getAttrName())
                    .value(paramDO.getAttrVal())
                    .build());
        }
        return new ArrayList<>(groupIdAndGroupMap.values());
    }

    private ProductSkuSpecRspVO toSkuSpecRspVO(ProductSkuSpecDO skuSpecDO) {
        return ProductSkuSpecRspVO.builder()
                .attrId(skuSpecDO.getAttrId())
                .attrName(skuSpecDO.getAttrName())
                .attrValId(skuSpecDO.getAttrValId())
                .value(skuSpecDO.getAttrVal())
                .build();
    }

    /**
     * 自底向上拼接分类路径，如：美妆个护 &gt; 护肤 &gt; 敏肌修护
     */
    private String buildCategoryPath(Long categoryId) {
        Deque<String> categoryNames = new ArrayDeque<>();
        Set<Long> visitedIds = new HashSet<>();
        Long currentId = categoryId;
        while (Objects.nonNull(currentId) && currentId > 0
                && visitedIds.add(currentId) && categoryNames.size() < MAX_CATEGORY_LEVEL) {
            ProductCategoryDO categoryDO = categoryDOMapper.selectByPrimaryKey(currentId);
            if (Objects.isNull(categoryDO)) {
                break;
            }
            categoryNames.addFirst(categoryDO.getName());
            currentId = categoryDO.getParentId();
        }
        return String.join(" > ", categoryNames);
    }

    /**
     * 数据库中以逗号分隔存储的图片字段转列表
     */
    private List<String> splitImages(String images) {
        if (StringUtils.isBlank(images)) {
            return Collections.emptyList();
        }
        return Arrays.stream(StringUtils.split(images, ","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
    }
}
