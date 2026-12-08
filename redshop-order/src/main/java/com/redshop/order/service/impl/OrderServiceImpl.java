package com.redshop.order.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Singleton;
import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson.JSON;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.rednote.context.holder.LoginUserContextHolder;
import com.redshop.inventory.api.dto.mq.InventoryChangeMqDTO;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.constant.RedisKeyConstants;
import com.redshop.order.domain.dataobject.OrderSubmitLogDO;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.domain.dataobject.TradeOrderItemDO;
import com.redshop.order.domain.mapper.OrderSubmitLogDOMapper;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.domain.mapper.TradeOrderItemDOMapper;
import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderResultCodeEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.enums.OrderSubmitStatusEnum;
import com.redshop.order.model.dto.OrderCacheDTO;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import com.redshop.order.model.dto.OrderTransitionDTO;
import com.redshop.order.model.vo.*;
import com.redshop.order.mq.OrderInventoryMqProducer;
import com.redshop.order.mq.OrderMqProducer;
import com.redshop.order.rpc.InventoryRpcService;
import com.redshop.order.rpc.LeafRpcService;
import com.redshop.order.rpc.ProductRpcService;
import com.redshop.order.rpc.StoreRpcService;
import com.redshop.order.service.OrderCacheService;
import com.redshop.order.service.OrderService;
import com.redshop.order.statemachine.OrderStateMachineSender;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 *
 * @author Jason Feng
 * @since 2026-11-30 21:39
 */
@Slf4j
@Service
public class OrderServiceImpl implements OrderService {
    // sql
    @Resource
    private TradeOrderDOMapper tradeOrderDOMapper;
    @Resource
    private TradeOrderItemDOMapper tradeOrderItemDOMapper;
    @Resource
    private OrderSubmitLogDOMapper orderSubmitLogDOMapper;
    // feign
    @Resource
    private StoreRpcService storeRpcService;
    @Resource
    private ProductRpcService productRpcService;
    @Resource
    private InventoryRpcService inventoryRpcService;
    @Resource
    private LeafRpcService leafRpcService;
    // mq
    @Resource
    private OrderMqProducer orderMqProducer;
    @Resource
    private OrderInventoryMqProducer orderInventoryMqProducer;
    // redis
    @Resource
    private RedisTemplate<String, Object> redisTemplate;
    // state machine
    @Resource
    private OrderStateMachineSender stateMachineSender;
    @Resource
    private OrderCacheService orderCacheService;


    /**
     * SKU 已上架状态
     */
    private static final Integer SKU_ON_SALE = 2;

    private static final String DEDUP_ACQUIRE_LUA = "lua/dedup_acquire.lua";


    /**
     * 结算页接口
     * <p>
     * 生成购物车快照（店铺信息 + sku列表信息 + 金额），写入redis缓存中，
     * 返回 checkoutToken 给前端，下单时使用该 token 校验
     *
     * @param reqVO 选中的商品
     * @return 购物车快照 + 结算token
     */
    @Override
    public Result<CheckoutRspVO> checkout(CheckoutReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();

        // 生成请求参数指纹
        String checkoutSnapshotId = SecureUtil.md5(JSON.toJSONString(reqVO));

        String redisKey = RedisKeyConstants.buildCheckoutSnapshotKey(userId, checkoutSnapshotId);
        String redisVal = (String) redisTemplate.opsForValue().get(redisKey);
        if (!StringUtils.isEmpty(redisVal)) {
            CheckoutRspVO rspVO = JSON.parseObject(redisVal, CheckoutRspVO.class);
            return Result.success(rspVO);
        }

        // 获取查询商品和商家信息
        Set<Long> skuIds = reqVO.getItems().stream()
                .map(CheckoutReqVO.CheckoutItemVO::getSkuId)
                .collect(Collectors.toSet());

        Set<Long> storeIds = reqVO.getItems().stream()
                .map(CheckoutReqVO.CheckoutItemVO::getStoreId)
                .collect(Collectors.toSet());

        // RPC: 调用商品服务
        CompletableFuture<List<CartSkuRspDTO>> skuResultFuture = CompletableFuture
                .supplyAsync(() -> productRpcService.findCartSkuList(new ArrayList<>(skuIds)));

        // RPC: 调用商家服务
        CompletableFuture<List<FindStoreRspDTO>> storeResultFuture = CompletableFuture
                .supplyAsync(() -> storeRpcService.findByIds(new ArrayList<>(storeIds)));

        CompletableFuture.allOf(skuResultFuture, storeResultFuture).join();

        // 校验所有 sku 是否存在
        List<CartSkuRspDTO> skuList = skuResultFuture.join();
        if (CollUtil.isEmpty(skuList) || CollUtil.size(skuList) != CollUtil.size(skuIds)) {
            throw new BusinessException(OrderResultCodeEnum.SKU_NOT_FOUND);
        }
        Map<Long, CartSkuRspDTO> skuMap = skuList.stream()
                .collect(Collectors.toMap(
                        CartSkuRspDTO::getSkuId,
                        Function.identity(),
                        (a, b) -> a
                ));

        // 得到 storeId -> 店铺信息 映射
        List<FindStoreRspDTO> storeList = storeResultFuture.join();
        Map<Long, FindStoreRspDTO> storeMap = storeList.stream()
                .collect(Collectors.toMap(
                        FindStoreRspDTO::getId,
                        Function.identity(),
                        (a, b) -> a
                ));

        // 按店铺分组 + 计算金额
        Map<Long, List<OrderItemRspVO>> storeAndItemsMap = new LinkedHashMap<>();
        int itemCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CheckoutReqVO.CheckoutItemVO itemVO : reqVO.getItems()) {
            Long skuId = itemVO.getSkuId();
            CartSkuRspDTO sku = skuMap.get(skuId);

            // 校验 SKU 可售：未删除 + SKU 已上架 + SPU 已上架
            boolean skuOnSale = Objects.equals(SKU_ON_SALE, sku.getSkuStatus())
                    && !Boolean.TRUE.equals(sku.getSkuDeleted());
            boolean spuOnSale = Objects.equals(SKU_ON_SALE, sku.getSpuStatus())
                    && !Boolean.TRUE.equals(sku.getSpuDeleted());
            if (!skuOnSale || !spuOnSale || Objects.isNull(sku.getPrice())) {
                log.warn("==> 商品不可售, skuId: {}, skuStatus: {}, spuStatus: {}", sku.getSkuId(),
                        sku.getSkuStatus(), sku.getSpuStatus());
                throw new BusinessException(OrderResultCodeEnum.SKU_NOT_FOUND);
            }

            Integer quantity = itemVO.getQuantity();
            BigDecimal amount = sku.getPrice().multiply(BigDecimal.valueOf(quantity));
            itemCount += quantity;
            totalAmount = totalAmount.add(amount);

            OrderItemRspVO orderItemRspVO = OrderItemRspVO.builder()
                    .skuId(sku.getSkuId())
                    .spuId(sku.getSpuId())
                    .skuName(sku.getSpuTitle())
                    .skuImage(StringUtils.isNotBlank(sku.getSkuImage()) ? sku.getSkuImage() : sku.getMainImage())
                    .specText(sku.getSpecText())
                    .price(sku.getPrice())
                    .quantity(quantity)
                    .amount(amount)
                    .build();
            storeAndItemsMap.computeIfAbsent(sku.getStoreId(), key -> new ArrayList<>()).add(orderItemRspVO);
        }

        // 组装按店铺分组的结果
        List<CheckoutRspVO.StoreGroup> storeGroups = new ArrayList<>(storeAndItemsMap.size());
        for (Map.Entry<Long, List<OrderItemRspVO>> entry : storeAndItemsMap.entrySet()) {
            List<OrderItemRspVO> items = entry.getValue();
            int groupItemCount = items.stream().mapToInt(OrderItemRspVO::getQuantity).sum();
            BigDecimal groupAmount = items.stream()
                    .map(OrderItemRspVO::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            storeGroups.add(CheckoutRspVO.StoreGroup.builder()
                    .storeId(entry.getKey())
                    .storeName(storeMap.get(entry.getKey()).getStoreName())
                    .itemCount(groupItemCount)
                    .totalAmount(groupAmount)
                    .items(items)
                    .build());
        }

        log.info("结算页预览, userId: {}, totalAmount: {}, 店铺数: {}",
                LoginUserContextHolder.getUserId(), totalAmount, storeGroups.size());

        String checkoutToken = UUID.randomUUID().toString().replace("-", "");

        // 暂不涉及运费与优惠，应付金额 = 商品总金额
        CheckoutRspVO checkoutRsp = CheckoutRspVO.builder()
                .stores(storeGroups)
                .itemCount(itemCount)
                .totalAmount(totalAmount)
                .payAmount(totalAmount)
                .checkoutSnapshotId(checkoutSnapshotId)
                .checkoutToken(checkoutToken)
                .receiverName("xxxx")       // TODO: 后续再改
                .receiverPhone("xxxx")
                .receiverProvince("xxxx")
                .receiverCity("xxxx")
                .receiverDistrict("xxxx")
                .receiverAddress("xxxx")
                .build();

        redisTemplate.opsForValue().set(redisKey, JSON.toJSONString(checkoutRsp),
                RedisKeyConstants.CHECKOUT_SNAPSHOT_EXPIRE, TimeUnit.SECONDS);
        log.info("结算页写入缓存，key:{}, checkoutToken: {}", redisKey, checkoutToken);
        return Result.success(checkoutRsp);
    }


    @Override
    public Result<SubmitOrderRspVO> submitOrder(SubmitOrderReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();
        String checkoutSnapshotId = reqVO.getCheckoutSnapshotId();
        String checkoutToken = reqVO.getCheckoutToken();

        // 判断是否重复提交
        String idempotentKey = RedisKeyConstants.buildIdempotentKey(userId, reqVO.getRequestId());
        DefaultRedisScript<Long> script = buildLuaScript(DEDUP_ACQUIRE_LUA);
        Long result = redisTemplate.execute(script,
                Collections.singletonList(idempotentKey), 1,
                RedisKeyConstants.SUBMIT_IDEMPOTENT_EXPIRE);

        if (result == 0L) {
            throw new BusinessException(OrderResultCodeEnum.SUBMIT_DUPLICATE);
        }

        // 判断结算页快照是否存在、以及快照 ID 和 checkoutToken 是否相同
        String redisKey = RedisKeyConstants.buildCheckoutSnapshotKey(userId, checkoutSnapshotId);
        String redisVal = (String) redisTemplate.opsForValue().get(redisKey);

        if (StringUtils.isEmpty(redisVal)) {
            throw new BusinessException(OrderResultCodeEnum.CHECKOUT_EXPIRED);
        }
        CheckoutRspVO checkoutRspVO = JSON.parseObject(redisVal, CheckoutRspVO.class);
        if (!StringUtils.equals(checkoutRspVO.getCheckoutSnapshotId(), checkoutSnapshotId) ||
                !StringUtils.equals(checkoutRspVO.getCheckoutToken(), checkoutToken)) {
            throw new BusinessException(OrderResultCodeEnum.CHECKOUT_EXPIRED);
        }

        // 预扣库存（Redis 分桶，失败直接返回库存不足）
        List<InventoryItemReqDTO> inventoryItems = checkoutRspVO.getStores().stream()
                .flatMap(storeGroup -> storeGroup.getItems().stream())
                .map(item -> InventoryItemReqDTO.builder()
                        .skuId(item.getSkuId())
                        .quantity(item.getQuantity())
                        .build())
                .collect(Collectors.toList());

        String tradeNo = leafRpcService.generateTradeNo();
        Result<?> deductResult = inventoryRpcService.prededuct(tradeNo, userId, inventoryItems);
        if (Objects.isNull(deductResult) || !deductResult.isSuccess()) {
            log.warn("==> 预扣库存失败, userId: {}, tradeNo: {}, message: {}",
                    userId, tradeNo, Objects.isNull(deductResult) ? "库存服务无响应" : deductResult.getMessage());
            throw new BusinessException(OrderResultCodeEnum.INVENTORY_NOT_ENOUGH);
        }

        // 发事务消息（本地事务写 order_submit_log，消费端异步建单）
        List<OrderSubmitMqDTO.OrderItem> orderItems = checkoutRspVO.getStores().stream()
                .flatMap(group -> group.getItems().stream()
                        .map(item -> OrderSubmitMqDTO.OrderItem.builder()
                                .skuId(item.getSkuId())
                                .spuId(item.getSpuId())
                                .storeId(group.getStoreId())
                                .storeName(group.getStoreName())
                                .skuName(item.getSkuName())
                                .skuImage(item.getSkuImage())
                                .specText(item.getSpecText())
                                .price(item.getPrice())
                                .quantity(item.getQuantity())
                                .amount(item.getAmount())
                                .build()))
                .toList();

        OrderSubmitMqDTO mqDTO = OrderSubmitMqDTO.builder()
                .tradeNo(tradeNo)
                .userId(userId)
                .itemCount(checkoutRspVO.getItemCount())
                .totalAmount(checkoutRspVO.getTotalAmount())
                .receiverName(checkoutRspVO.getReceiverName())
                .receiverPhone(checkoutRspVO.getReceiverPhone())
                .receiverProvince(checkoutRspVO.getReceiverProvince())
                .receiverCity(checkoutRspVO.getReceiverCity())
                .receiverDistrict(checkoutRspVO.getReceiverDistrict())
                .receiverAddress(checkoutRspVO.getReceiverAddress())
                .remark(checkoutRspVO.getRemark())
                .submitTime(System.currentTimeMillis())
                .items(orderItems)
                .build();

        try {
            TransactionSendResult sendResult = orderMqProducer.sendSubmitMessage(mqDTO);
            if (Objects.isNull(sendResult)
                    || LocalTransactionState.ROLLBACK_MESSAGE.equals(sendResult.getLocalTransactionState())) {
                // 本地事务失败：消息不会投递，必须把刚扣的库存还回去
                log.error("==> 下单事务消息本地事务回滚，回滚库存, tradeNo: {}", tradeNo);
                rollbackInventory(tradeNo, userId, 3, inventoryItems);
                throw new BusinessException(OrderResultCodeEnum.SUBMIT_FAIL);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("==> 发送下单事务消息异常，回滚库存, tradeNo: {}", tradeNo, e);
            rollbackInventory(tradeNo, userId, 3, inventoryItems);
            throw new BusinessException(OrderResultCodeEnum.SUBMIT_FAIL);
        }

        log.info("==> 下单提交成功, userId: {}, tradeNo: {}", userId, tradeNo);

        SubmitOrderRspVO rspVO = SubmitOrderRspVO.builder()
                .tradeNo(tradeNo)
                .status(OrderSubmitStatusEnum.PROCESSING.getCode())
                .build();

        return Result.success(rspVO);
    }

    @Override
    public Result<SubmitOrderResultRspVO> getSubmitResult(String tradeNo) {
        if (StringUtils.isBlank(tradeNo)) {
            throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
        }
        OrderSubmitLogDO submitLog = orderSubmitLogDOMapper.selectByTradeNo(tradeNo);
        if (Objects.isNull(submitLog)) {
            throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
        }

        List<TradeOrderDO> orders = tradeOrderDOMapper.selectByTradeNo(tradeNo);
        List<SubmitOrderResultRspVO.OrderBriefVO> orderBriefs = orders.stream()
                .map(order -> SubmitOrderResultRspVO.OrderBriefVO.builder()
                        .orderId(order.getOrderId())
                        .storeId(order.getStoreId())
                        .storeName(order.getStoreName())
                        .orderStatus(order.getOrderStatus())
                        .payAmount(order.getPayAmount())
                        .build())
                .collect(Collectors.toList());

        return Result.success(SubmitOrderResultRspVO.builder()
                .tradeNo(tradeNo)
                .status(submitLog.getStatus())
                .errorMsg(submitLog.getErrorMsg())
                .orders(orderBriefs)
                .build());
    }

    @Override
    public Result<?> payOrder(PayOrderReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();
        Long orderId = reqVO.getOrderId();

        // 1. 优先读缓存，未命中回源 DB 并回填
        OrderDetailRspVO detail = loadOrderDetail(userId, orderId);
        if (Objects.isNull(detail)) {
            TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(orderId);
            if (Objects.isNull(order)) {
                throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
            }
            throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_BELONG_TO_USER);
        }
        // 2. 幂等：已支付直接返回成功
        if (Objects.equals(OrderStatusEnum.PAID.getCode(), detail.getOrderStatus())) {
            log.info("==> 订单已支付，按幂等处理, orderId: {}", orderId);
            return Result.success();
        }
        // 3. 超时校验
        if (Objects.nonNull(detail.getOrderCloseTime())
                && LocalDateTime.now().isAfter(detail.getOrderCloseTime())) {
            throw new BusinessException(OrderResultCodeEnum.ORDER_EXPIRED);
        }

        List<InventoryItemReqDTO> items = detail.getItems().stream()
                .map(item -> InventoryItemReqDTO.builder()
                        .skuId(item.getSkuId())
                        .quantity(item.getQuantity())
                        .build())
                .toList();

        String payTradeNo = "PAY" + orderId + System.currentTimeMillis();
        OrderTransitionDTO payload = OrderTransitionDTO.builder()
                .userId(userId)
                .tradeNo(detail.getTradeNo())
                .orderId(orderId)
                .items(items)
                .payType(Objects.isNull(reqVO.getPayType()) ? 1 : reqVO.getPayType())
                .payTradeNo(payTradeNo)
                .operatorId(userId)
                .build();

        boolean accepted = stateMachineSender.sendEvent(orderId,
                OrderStatusEnum.fromCode(detail.getOrderStatus()), OrderEventEnum.PAY, payload);
        if (!accepted) {
            // 缓存状态可能过期，回源 DB 重建后重试一次
            TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(orderId);
            if (Objects.isNull(order)) {
                throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
            }
            accepted = stateMachineSender.sendEvent(orderId,
                    OrderStatusEnum.fromCode(order.getOrderStatus()), OrderEventEnum.PAY, payload);
            if (!accepted) {
                throw new BusinessException(OrderResultCodeEnum.ORDER_STATUS_ILLEGAL);
            }
        }
        log.info("==> 订单支付成功, userId: {}, orderId: {}, payTradeNo: {}", userId, orderId, payTradeNo);
        return Result.success();
    }

    @Override
    public Result<?> cancelOrder(CancelOrderReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();
        Long orderId = reqVO.getOrderId();

        // 1. 优先读缓存，未命中回源 DB 并回填
        OrderDetailRspVO detail = loadOrderDetail(userId, orderId);
        if (Objects.isNull(detail)) {
            TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(orderId);
            if (Objects.isNull(order)) {
                throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
            }
            throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_BELONG_TO_USER);
        }
        // 2. 幂等：已取消/已超时直接返回成功
        if (Objects.equals(OrderStatusEnum.CANCELLED.getCode(), detail.getOrderStatus())
                || Objects.equals(OrderStatusEnum.TIME_OUT.getCode(), detail.getOrderStatus())) {
            log.info("==> 订单已关闭，按幂等处理, orderId: {}", orderId);
            return Result.success();
        }

        List<InventoryItemReqDTO> items = detail.getItems().stream()
                .map(item -> InventoryItemReqDTO.builder()
                        .skuId(item.getSkuId())
                        .quantity(item.getQuantity())
                        .build())
                .toList();

        OrderTransitionDTO payload = OrderTransitionDTO.builder()
                .userId(userId)
                .tradeNo(detail.getTradeNo())
                .orderId(orderId)
                .operatorId(userId)
                .items(items)
                .remark(reqVO.getReason())
                .build();

        boolean accepted = stateMachineSender.sendEvent(orderId,
                OrderStatusEnum.fromCode(detail.getOrderStatus()), OrderEventEnum.CANCEL, payload);
        if (!accepted) {
            // 缓存状态可能过期，回源 DB 重建后重试一次
            TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(orderId);
            if (Objects.isNull(order)) {
                throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
            }
            accepted = stateMachineSender.sendEvent(orderId,
                    OrderStatusEnum.fromCode(order.getOrderStatus()), OrderEventEnum.CANCEL, payload);
            if (!accepted) {
                throw new BusinessException(OrderResultCodeEnum.ORDER_STATUS_ILLEGAL);
            }
        }
        log.info("==> 订单取消成功, userId: {}, orderId: {}, reason: {}", userId, orderId, reqVO.getReason());
        return Result.success();
    }


    @Override
    public PageResult<OrderListRspVO> findOrderList(FindOrderListReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();
        int pageNo = Objects.isNull(reqVO.getPageNo()) || reqVO.getPageNo() < 1 ? 1 : reqVO.getPageNo();
        int pageSize = Objects.isNull(reqVO.getPageSize()) || reqVO.getPageSize() < 1
                ? 10 : Math.min(reqVO.getPageSize(), 50);
        Integer status = Objects.isNull(reqVO.getOrderStatus()) ? 0 : reqVO.getOrderStatus();
        long offset = PageResult.getOffset(pageNo, pageSize);

        // 1. 列表索引：ZSet 分页 + 总数（pipeline，一次往返；未构建时查 DB 全量订单重建）
        OrderCacheService.OrderIdPage idPage = orderCacheService.rangeOrderIds(userId, status, offset, pageSize);
        if (Objects.isNull(idPage)) {
            // 负缓存命中：该状态确实没有订单，直接返回，避免每次回源 DB（缓存穿透）
            if (orderCacheService.isOrderListEmpty(userId, status)) {
                return PageResult.success(Collections.emptyList(), pageNo, 0L, pageSize);
            }
            List<TradeOrderDO> allOrders = tradeOrderDOMapper.selectAllByBuyer(userId);
            orderCacheService.rebuildOrderIndex(userId, allOrders, status);
            idPage = orderCacheService.rangeOrderIds(userId, status, offset, pageSize);
        }
        // 重建后仍为空：说明该状态下确实没有订单，打空标记，30 秒内不再回源
        if (Objects.isNull(idPage)) {
            orderCacheService.markOrderListEmpty(userId, status);
            return PageResult.success(Collections.emptyList(), pageNo, 0L, pageSize);
        }
        List<Long> orderIds = idPage.getOrderIds();
        long totalCount = idPage.getTotalCount();
        if (totalCount == 0 || CollUtil.isEmpty(orderIds)) {
            return PageResult.success(Collections.emptyList(), pageNo, totalCount, pageSize);
        }

        // 2. 批量读详情缓存（pipeline，一次往返）
        List<OrderCacheDTO> cachedList = orderCacheService.getOrderDetails(orderIds);
        Map<Long, OrderDetailRspVO> detailMap = new HashMap<>(orderIds.size());
        List<Long> missIds = new ArrayList<>();
        for (int i = 0; i < orderIds.size(); i++) {
            OrderCacheDTO cached = cachedList.get(i);
            if (Objects.nonNull(cached) && Objects.equals(cached.getBuyerId(), userId)) {
                detailMap.put(orderIds.get(i), cached.getDetail());
            } else {
                missIds.add(orderIds.get(i));
            }
        }

        // 3. 未命中的批量回源 DB，并批量回填缓存（pipeline）
        if (!missIds.isEmpty()) {
            List<TradeOrderDO> orders = tradeOrderDOMapper.selectByOrderIds(missIds);
            Map<Long, List<OrderItemRspVO>> itemMap = tradeOrderItemDOMapper.selectByOrderIds(missIds).stream()
                    .collect(Collectors.groupingBy(TradeOrderItemDO::getOrderId,
                            Collectors.mapping(this::toItemVO, Collectors.toList())));
            List<OrderCacheDTO> toCache = new ArrayList<>(orders.size());
            for (TradeOrderDO order : orders) {
                if (!Objects.equals(order.getBuyerId(), userId)) {
                    continue;
                }
                OrderDetailRspVO detail = buildOrderDetail(order,
                        itemMap.getOrDefault(order.getOrderId(), Collections.emptyList()));
                detailMap.put(order.getOrderId(), detail);
                toCache.add(OrderCacheDTO.builder().buyerId(userId).detail(detail).build());
            }
            orderCacheService.cacheOrderDetails(toCache);
        }

        List<OrderListRspVO> result = orderIds.stream()
                .map(detailMap::get)
                .filter(Objects::nonNull)
                .map(this::toListVO)
                .collect(Collectors.toList());
        return PageResult.success(result, pageNo, totalCount, pageSize);
    }

    @Override
    public Result<OrderDetailRspVO> findOrderDetail(FindOrderDetailReqVO reqVO) {
        Long userId = LoginUserContextHolder.getUserId();
        OrderDetailRspVO detail = loadOrderDetail(userId, reqVO.getOrderId());
        if (Objects.nonNull(detail)) {
            return Result.success(detail);
        }
        // 缓存和 DB 都没有：区分「不存在」和「无权」
        TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(reqVO.getOrderId());
        if (Objects.isNull(order)) {
            throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_EXIST);
        }
        throw new BusinessException(OrderResultCodeEnum.ORDER_NOT_BELONG_TO_USER);
    }

    /**
     * 优先读缓存，未命中查 DB 并回填
     *
     * @return null 表示订单不存在或不属于该用户
     */
    private OrderDetailRspVO loadOrderDetail(Long userId, Long orderId) {
        OrderCacheDTO cached = orderCacheService.getOrderDetail(orderId);
        if (Objects.nonNull(cached)) {
            return Objects.equals(cached.getBuyerId(), userId) ? cached.getDetail() : null;
        }

        TradeOrderDO order = tradeOrderDOMapper.selectByOrderId(orderId);
        if (Objects.isNull(order) || !Objects.equals(order.getBuyerId(), userId)) {
            return null;
        }
        OrderDetailRspVO detail = buildOrderDetail(order);
        orderCacheService.cacheOrderDetail(OrderCacheDTO.builder().buyerId(userId).detail(detail).build());
        return detail;
    }

    /**
     * 从 DB 订单构建详情（单订单，查一次明细）
     */
    private OrderDetailRspVO buildOrderDetail(TradeOrderDO order) {
        List<OrderItemRspVO> items = tradeOrderItemDOMapper.selectByOrderId(order.getOrderId()).stream()
                .map(this::toItemVO)
                .collect(Collectors.toList());
        return buildOrderDetail(order, items);
    }

    /**
     * 从 DB 订单构建详情（明细已批量查好）
     */
    private OrderDetailRspVO buildOrderDetail(TradeOrderDO order, List<OrderItemRspVO> items) {
        return OrderDetailRspVO.builder()
                .orderId(order.getOrderId())
                .tradeNo(order.getTradeNo())
                .orderStatus(order.getOrderStatus())
                .storeId(order.getStoreId())
                .storeName(order.getStoreName())
                .itemCount(order.getItemCount())
                .totalAmount(order.getTotalAmount())
                .payAmount(order.getPayAmount())
                .payType(order.getPayType())
                .payTime(order.getPayTime())
                .payTradeNo(order.getPayTradeNo())
                .receiverName(order.getReceiverName())
                .receiverPhone(order.getReceiverPhone())
                .receiverProvince(order.getReceiverProvince())
                .receiverCity(order.getReceiverCity())
                .receiverDistrict(order.getReceiverDistrict())
                .receiverAddress(order.getReceiverAddress())
                .remark(order.getRemark())
                .orderCloseTime(order.getOrderCloseTime())
                .createTime(order.getCreateTime())
                .items(items)
                .build();
    }

    /**
     * 订单详情 -> 列表项
     */
    private OrderListRspVO toListVO(OrderDetailRspVO detail) {
        return OrderListRspVO.builder()
                .orderId(detail.getOrderId())
                .tradeNo(detail.getTradeNo())
                .storeId(detail.getStoreId())
                .storeName(detail.getStoreName())
                .orderStatus(detail.getOrderStatus())
                .itemCount(detail.getItemCount())
                .payAmount(detail.getPayAmount())
                .createTime(detail.getCreateTime())
                .items(detail.getItems())
                .build();
    }

    private OrderItemRspVO toItemVO(TradeOrderItemDO item) {
        return OrderItemRspVO.builder()
                .skuId(item.getSkuId())
                .spuId(item.getSpuId())
                .skuName(item.getSkuName())
                .skuImage(item.getSkuImage())
                .specText(item.getSpecText())
                .price(item.getPrice())
                .quantity(item.getQuantity())
                .amount(item.getAmount())
                .build();
    }

    /**
     * 回滚库存（下单失败补偿）：订单尚未创建，直接发普通消息让库存服务回滚
     */
    private void rollbackInventory(String tradeNo, Long userId, Integer bizType, List<InventoryItemReqDTO> items) {
        try {
            InventoryChangeMqDTO mqDTO = InventoryChangeMqDTO.builder()
                    .tradeNo(tradeNo)
                    .userId(userId)
                    .operateType(bizType)
                    .items(items)
                    .build();
            String tag = switch (bizType) {
                case 3 -> MQConstants.TAG_INVENTORY_CANCELLED;
                case 4 -> MQConstants.TAG_INVENTORY_TIME_OUT;
                case 5 -> MQConstants.TAG_INVENTORY_REFUND;
                default -> null;
            };
            if (StringUtils.isBlank(tag)) {
                log.info("下单失败，库存补偿失败！不存在的bizType={}", bizType);
            }
            orderInventoryMqProducer.sendInventoryChangeAsync(mqDTO, tag);
            log.info("下单失败，库存补偿回滚消息已发送, tradeNo: {}, bizType: {}", tradeNo, bizType);
        } catch (Exception e) {
            log.error("下单失败，库存补偿回滚消息发送异常, tradeNo: {}", tradeNo, e);
        }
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
