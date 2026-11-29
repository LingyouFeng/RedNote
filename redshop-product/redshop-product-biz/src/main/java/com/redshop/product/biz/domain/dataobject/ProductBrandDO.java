package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * product_brand表实体类
 *
 * @author Jason Feng
 * @since 2026-11-29 15:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductBrandDO {

    private Long id;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 品牌 logo
     */
    private String brandLogo;

    /**
     * 品牌排序
     */
    private Integer sort;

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
