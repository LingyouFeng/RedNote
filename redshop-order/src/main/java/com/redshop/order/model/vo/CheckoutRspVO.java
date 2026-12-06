package com.redshop.order.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 结算页数据：按店铺分组的商品 + 金额
 *
 * @author Jason Feng
 * @since 2026-12-04 15:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutRspVO {

    /**
     * 按店铺分组的商品
     */
    private List<StoreGroup> stores;

    /**
     * 商品总件数
     */
    private Integer itemCount;

    /**
     * 商品总金额
     */
    private BigDecimal totalAmount;

    /**
     * 应付金额（暂无运费/优惠，等于商品总金额）
     */
    private BigDecimal payAmount;

    private String checkoutSnapshotId;

    private String checkoutToken;

    private String receiverName;

    private String receiverPhone;

    private String receiverProvince;

    private String receiverCity;

    private String receiverDistrict;

    private String receiverAddress;

    private String remark;

    /**
     * 店铺分组
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StoreGroup {

        private Long storeId;

        private String storeName;

        /**
         * 该店铺的商品件数
         */
        private Integer itemCount;

        /**
         * 该店铺小计
         */
        private BigDecimal totalAmount;

        private List<OrderItemRspVO> items;
    }
}
