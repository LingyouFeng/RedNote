package com.redshop.store.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * store表实体类
 *
 * @author Jason Feng
 * @since 2026-11-29 17:45
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreDO {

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

    /**
     * 状态：0 未禁用，1 禁用
     */
    private Boolean isDisabled;

    /**
     * 软删除：0 未删除，1 删除
     */
    private Boolean isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
