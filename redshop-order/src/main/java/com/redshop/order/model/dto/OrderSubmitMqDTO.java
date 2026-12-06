package com.redshop.order.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 下单消息（事务消息体）
 * <p>
 * 下单接口在预扣库存成功后发送该消息，消费端负责：
 * 1. 按店铺拆单写 trade_order / trade_order_item
 * 2. 发消息清理购物车
 * 3. 发延迟消息做超时关单
 * <p>
 * 商品信息在提交时已快照（价格可能变化），因此消息里带全量快照，消费端不再查商品服务。
 *
 * @author Jason Feng
 * @since 2026-12-02 17:00
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSubmitMqDTO {

    /**
     * 父单号
     */
    private String tradeNo;

    /**
     * 买家用户 ID
     */
    private Long userId;

    /**
     * 商品件数
     */
    private Integer itemCount;

    /**
     * 订单总金额
     */
    private BigDecimal totalAmount;

    private String receiverName;

    private String receiverPhone;

    private String receiverProvince;

    private String receiverCity;

    private String receiverDistrict;

    private String receiverAddress;

    private String remark;

    /**
     * 提交时间戳（毫秒），用于计算支付超时时间
     */
    private Long submitTime;

    /**
     * 商品快照
     */
    private List<OrderItem> items;

    /**
     * 商品快照项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItem {

        private Long skuId;

        private Long spuId;

        private Long storeId;

        private String storeName;

        private String skuName;

        private String skuImage;

        private String specText;

        private BigDecimal price;

        private Integer quantity;

        private BigDecimal amount;
    }
}
