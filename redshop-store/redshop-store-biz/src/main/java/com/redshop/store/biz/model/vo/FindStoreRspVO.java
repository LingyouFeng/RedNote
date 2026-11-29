package com.redshop.store.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商家信息
 *
 * @author Jason Feng
 * @since 2026-11-29 17:48
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindStoreRspVO {

    /**
     * 店铺 ID
     */
    private Long storeId;

    /**
     * 店铺名称
     */
    private String storeName;

    /**
     * 店铺 logo
     */
    private String storeLogo;

    /**
     * 店铺简介
     */
    private String storeDesc;

    /**
     * 店铺类型：1 个人店，2 企业店，3 旗舰店
     */
    private Integer storeType;

    /**
     * 粉丝数
     */
    private Integer fansCount;

    /**
     * 在售商品数
     */
    private Integer productCount;

    /**
     * 店铺评分
     */
    private BigDecimal rating;

    /**
     * 发货地
     */
    private String location;
}
