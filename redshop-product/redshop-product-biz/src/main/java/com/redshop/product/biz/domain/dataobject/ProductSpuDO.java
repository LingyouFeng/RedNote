package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * product_spu表实体类
 *
 * @author Jason Feng
 * @since 2026-11-29 15:30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSpuDO {

    private Long id;

    /**
     * SPU 编码，业务唯一
     */
    private String spuCode;

    /**
     * 商品标题
     */
    private String title;

    /**
     * 副标题/卖点
     */
    private String subTitle;

    /**
     * 商品分类 ID
     */
    private Long categoryId;

    /**
     * 商品品牌 ID
     */
    private Long brandId;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * 主图 URL
     */
    private String mainImage;

    /**
     * 轮播图，逗号分隔
     */
    private String carouselImages;

    /**
     * 详情展示图，逗号分隔
     */
    private String detailImages;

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
