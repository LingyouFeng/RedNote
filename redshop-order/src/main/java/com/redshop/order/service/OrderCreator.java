package com.redshop.order.service;

import cn.hutool.core.collection.CollUtil;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.domain.dataobject.TradeOrderItemDO;
import com.redshop.order.domain.mapper.OrderSubmitLogDOMapper;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.domain.mapper.TradeOrderItemDOMapper;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.enums.OrderSubmitStatusEnum;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import com.redshop.order.rpc.LeafRpcService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 订单创建器
 * <p>
 * 按店铺拆单，写 trade_order / trade_order_item，并更新下单流水状态。
 * 由 {@link com.redshop.order.mq.OrderCreatedTransactionListener} 在本地事务里调用，
 * 保证「建单 + 订单创建事件投递」原子。
 *
 * @author Jason Feng
 * @since 2026-12-08 20:20
 */
@Slf4j
@Component
public class OrderCreator {

    /**
     * 待支付超时时间（分钟）
     */
    private static final int PAY_TIMEOUT_MINUTES = 30;

    @Resource
    private TradeOrderDOMapper tradeOrderDOMapper;
    @Resource
    private TradeOrderItemDOMapper tradeOrderItemDOMapper;
    @Resource
    private OrderSubmitLogDOMapper orderSubmitLogDOMapper;
    @Resource
    private LeafRpcService leafRpcService;

    /**
     * 按店铺拆单并落库，调用方负责事务
     *
     * @return 本次创建的订单（供事务提交后刷新缓存）
     */
    public List<TradeOrderDO> create(OrderSubmitMqDTO mqDTO) {
        Map<Long, List<OrderSubmitMqDTO.OrderItem>> storeAndItemsMap = mqDTO.getItems().stream()
                .collect(Collectors.groupingBy(OrderSubmitMqDTO.OrderItem::getStoreId,
                        LinkedHashMap::new, Collectors.toList()));

        LocalDateTime closeTime = LocalDateTime.now().plusMinutes(PAY_TIMEOUT_MINUTES);
        List<TradeOrderDO> orders = new ArrayList<>(storeAndItemsMap.size());

        for (Map.Entry<Long, List<OrderSubmitMqDTO.OrderItem>> entry : storeAndItemsMap.entrySet()) {
            Long storeId = entry.getKey();
            List<OrderSubmitMqDTO.OrderItem> storeItems = entry.getValue();

            Long orderId = leafRpcService.generateOrderId();
            int itemCount = storeItems.stream().mapToInt(OrderSubmitMqDTO.OrderItem::getQuantity).sum();
            BigDecimal totalAmount = storeItems.stream()
                    .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            TradeOrderDO order = TradeOrderDO.builder()
                    .orderId(orderId)
                    .tradeNo(mqDTO.getTradeNo())
                    .buyerId(mqDTO.getUserId())
                    .storeId(storeId)
                    .storeName(nullToEmpty(storeItems.get(0).getStoreName()))
                    .orderStatus(OrderStatusEnum.CREATED.getCode())
                    .itemCount(itemCount)
                    .totalAmount(totalAmount)
                    .payAmount(totalAmount)
                    .payType(0)
                    .payTradeNo("")
                    .receiverName(nullToEmpty(mqDTO.getReceiverName()))
                    .receiverPhone(nullToEmpty(mqDTO.getReceiverPhone()))
                    .receiverProvince(nullToEmpty(mqDTO.getReceiverProvince()))
                    .receiverCity(nullToEmpty(mqDTO.getReceiverCity()))
                    .receiverDistrict(nullToEmpty(mqDTO.getReceiverDistrict()))
                    .receiverAddress(nullToEmpty(mqDTO.getReceiverAddress()))
                    .remark(nullToEmpty(mqDTO.getRemark()))
                    .closeType(0)
                    .orderCloseTime(closeTime)
                    .isDeleted(0)
                    .build();
            tradeOrderDOMapper.insert(order);
            orders.add(order);

            List<TradeOrderItemDO> orderItems = storeItems.stream()
                    .map(item -> TradeOrderItemDO.builder()
                            .orderId(orderId)
                            .tradeNo(mqDTO.getTradeNo())
                            .spuId(item.getSpuId())
                            .skuId(item.getSkuId())
                            .skuName(nullToEmpty(item.getSkuName()))
                            .skuImage(nullToEmpty(item.getSkuImage()))
                            .specText(nullToEmpty(item.getSpecText()))
                            .price(item.getPrice())
                            .quantity(item.getQuantity())
                            .amount(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                            .build())
                    .collect(Collectors.toList());
            tradeOrderItemDOMapper.batchInsert(orderItems);
        }

        orderSubmitLogDOMapper.updateStatus(mqDTO.getTradeNo(), OrderSubmitStatusEnum.SUCCESS.getCode(), "");
        log.info("## 拆单完成, tradeNo: {}, 店铺数: {}, 订单号: {}", mqDTO.getTradeNo(), orders.size(),
                orders.stream().map(TradeOrderDO::getOrderId).collect(Collectors.toList()));
        return orders;
    }

    /**
     * 按父单号查询订单（事务重试 / 缓存补偿用）
     */
    public List<TradeOrderDO> findByTradeNo(String tradeNo) {
        return tradeOrderDOMapper.selectByTradeNo(tradeNo);
    }

    /**
     * 订单是否已经创建（幂等 / 事务回查用）
     */
    public boolean exists(String tradeNo) {
        return CollUtil.isNotEmpty(tradeOrderDOMapper.selectByTradeNo(tradeNo));
    }

    /**
     * 字符串空值兜底：订单相关字段在库里是 NOT NULL，显式传 null 会被 MySQL 拒绝
     */
    private String nullToEmpty(String value) {
        return Objects.isNull(value) ? "" : value;
    }
}
