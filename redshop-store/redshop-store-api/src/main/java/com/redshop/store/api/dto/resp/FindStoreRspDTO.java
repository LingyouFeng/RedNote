package com.redshop.store.api.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商家店铺信息
 *
 * @author Jason Feng
 * @since 2026-11-29 17:40
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindStoreRspDTO {

    /**
     * 店铺 ID
     */
    private Long id;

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
     * 商家账号 ID
     */
    private Long ownerUserId;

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
