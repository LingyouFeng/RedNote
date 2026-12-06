package com.redshop.order.consumer;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.order.constant.MQConstants;
import com.redshop.order.domain.dataobject.TradeOrderDO;
import com.redshop.order.domain.dataobject.TradeOrderItemDO;
import com.redshop.order.domain.mapper.OrderSubmitLogDOMapper;
import com.redshop.order.domain.mapper.TradeOrderDOMapper;
import com.redshop.order.domain.mapper.TradeOrderItemDOMapper;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.enums.OrderSubmitStatusEnum;
import com.redshop.order.model.dto.OrderSubmitMqDTO;
import com.redshop.order.mq.OrderMqProducer;
import com.redshop.order.rpc.LeafRpcService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 下单消费者：真正建单的地方
 * <p>
 * 流程：拆单（按店铺）-> 写 trade_order / trade_order_item -> 清购物车 -> 发超时关单延迟消息。
 * 幂等：trade_no 已有订单则只补做后续动作；order_id 唯一键兜住并发重复消费。
 *
 * @author Jason Feng
 * @since 2026-12-02 17:25
 */
@Slf4j
@Component
@RocketMQMessageListener(consumerGroup = MQConstants.CONSUMER_GROUP_ORDER_SUBMIT,
        topic = MQConstants.TOPIC_ORDER_SUBMIT)
public class OrderSubmitConsumer implements RocketMQListener<String> {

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
    @Resource
    private OrderMqProducer orderMqProducer;
    @Resource
    private TransactionTemplate transactionTemplate;

    @Override
    public void onMessage(String body) {
        log.info("消费到了MQ【下单】, {}...", body);

        OrderSubmitMqDTO mqDTO;
        try {
            mqDTO = JSON.parseObject(body, OrderSubmitMqDTO.class);
        } catch (Exception e) {
            log.error("解析下单消息失败，丢弃, body: {}", body, e);
            return;
        }

        if (Objects.isNull(mqDTO) || Objects.isNull(mqDTO.getTradeNo())
                || CollUtil.isEmpty(mqDTO.getItems())) {
            log.warn("下单消息缺少必要字段，丢弃: {}", body);
            return;
        }

        String tradeNo = mqDTO.getTradeNo();

        // 已经建过单，只补做后续动作（清购物车、发延迟消息）
        List<TradeOrderDO> existedOrders = tradeOrderDOMapper.selectByTradeNo(tradeNo);
        if (CollUtil.isNotEmpty(existedOrders)) {
            log.warn("订单已存在，按幂等处理, tradeNo: {}, 订单数: {}", tradeNo, existedOrders.size());
            return;
        }

        try {
            transactionTemplate.executeWithoutResult(status -> createOrders(mqDTO));
            orderSubmitLogDOMapper.updateStatus(tradeNo, OrderSubmitStatusEnum.SUCCESS.getCode(), "");
            log.info("## 下单成功, tradeNo: {}, 商品数: {}", tradeNo, mqDTO.getItems().size());
        } catch (DuplicateKeyException e) {
            // 幂等 2：并发重复消费撞了 order_id 唯一键，说明另一条消息已经建好单
            log.warn("## 下单并发冲突，按幂等处理, tradeNo: {}", tradeNo);
        } catch (Exception e) {
            log.error("## 下单失败，等待 MQ 重试, tradeNo: {}", tradeNo, e);
            throw e;
        }

        // 建单后的后续动作：清购物车 + 发超时关单延迟消息
        List<Long> skuIds = mqDTO.getItems().stream()
                .map(OrderSubmitMqDTO.OrderItem::getSkuId)
                .distinct()
                .collect(Collectors.toList());
        orderMqProducer.sendClearCartMessage(mqDTO.getUserId(), skuIds);

        List<InventoryItemReqDTO> inventoryItemReqDTOS = mqDTO.getItems().stream()
                .map(item ->
                        InventoryItemReqDTO.builder().skuId(item.getSkuId()).quantity(item.getQuantity()).build()
                ).toList();
        orderMqProducer.sendOrderCloseDelayMessage(mqDTO.getTradeNo(), mqDTO.getUserId(), inventoryItemReqDTOS);
    }

    /**
     * 按店铺拆单，写入订单主表与明细表（整体在一个本地事务里）
     */
    private void createOrders(OrderSubmitMqDTO mqDTO) {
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

        log.info("## 拆单完成, tradeNo: {}, 店铺数: {}, 订单号: {}", mqDTO.getTradeNo(), orders.size(),
                orders.stream().map(TradeOrderDO::getOrderId).collect(Collectors.toList()));
    }

    /**
     * 字符串空值兜底：订单相关字段在库里是 NOT NULL，显式传 null 会被 MySQL 拒绝
     */
    private String nullToEmpty(String value) {
        return Objects.isNull(value) ? "" : value;
    }
}
