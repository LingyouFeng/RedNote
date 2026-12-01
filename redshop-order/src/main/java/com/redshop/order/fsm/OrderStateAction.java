// package com.redshop.order.fsm;
//
// import com.redshop.order.domain.dataobject.TradeOrderDO;
// import com.redshop.order.domain.mapper.TradeOrderDOMapper;
// import com.redshop.order.domain.mapper.TradeOrderSnapshotDOMapper;
// import com.redshop.order.enums.OrderStatusChangeEnum;
// import lombok.extern.slf4j.Slf4j;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.stereotype.Component;
//
// import java.util.List;
//
// /**
//  *
//  * @author Jason Feng
//  * @since 2026-11-30 20:32
//  */
// @Component
// @Slf4j
// public abstract class OrderStateAction<T> extends AbstractStateAction<T, OrderInfoEntity, OrderStatusChangeEnum> {
//
//     /**
//      * 注入 defaultMQProducer
//      */
//     @Autowired
//     private DefaultProducer defaultProducer;
//
//     /**
//      * 注入 tradeOrderMapper
//      */
//     @Autowired
//     private TradeOrderDOMapper tradeOrderMapper;
//
//     /**
//      * 注入 tradeOrderSnapshotMapper
//      */
//     @Autowired
//     private TradeOrderSnapshotDOMapper tradeOrderSnapshotMapper;
//
//     /**
//      * 状态变更后，发送订单状态变更消息到MQ
//      *
//      * @param event
//      * @param context
//      * @return
//      */
//     @Override
//     protected void postStateChange(OrderStatusChangeEnum event, OrderInfoEntity context) {
//         if (context == null) {
//             return;
//         }
//
//         if (event.isSendEvent()) {
//             // 发送订单状态变更消息到MQ，把订单所有的状态变更都作为一个消息发送到MQ中
//             // 订单系统或者是其他系统，如果关注订单状态变更的事件，都可以去订阅该topic
// //            CreateOrderUpdateMQMessage message = CreateOrderUpdateMQMessage
// //                    .builder().orderId(context.getOrderId()).orderStatus(context.getOrderStatus()).build();
// //            log.info("订单模块-状态变更事件：{}, context：{}, message：{}", event, context, message);
// //            // 发送 MQ 消息
// //            defaultProducer.sendMessage(
// //                    RocketMQConstant.ORDER_STATUS_TOPIC,
// //                    JsonUtil.object2Json(message),
// //                    0,
// //                    "RocketMQ 消息处理订单状态变更数据");
//         }
//     }
//
//     /**
//      * 更新订单状态
//      *
//      * @param orderIdList
//      * @param orderStatus
//      */
//     protected void updateOrderStatus(List<Long> orderIdList, Integer orderStatus) {
//         TradeOrderDO tradeOrderDO = new TradeOrderDO();
//         tradeOrderDO.setOrderStatus(orderStatus);
//         for (Long orderId : orderIdList) {
//             tradeOrderDO.setOrderId(orderId);
//             tradeOrderMapper.updateByPrimaryKeySelective(tradeOrderDO);
//         }
//     }
// }