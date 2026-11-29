package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * product_sku表实体类
 *
 * @author Jason Feng
 * @since 2026-11-29 15:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSkuDO {

    private Long id;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * SKU 编码，业务唯一
     */
    private String skuCode;

    /**
     * 售价
     */
    private BigDecimal price;

    /**
     * SKU 图片
     */
    private String image;

    /**
     * 重量（kg）
     */
    private BigDecimal weight;

    /**
     * 状态：0 草稿，1 待上架，2 已上架，3 已下架，4 已售罄
     */
    private Integer status;

    /**
     * 软删除：0 未删除，1 删除
     */
    private Boolean isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
