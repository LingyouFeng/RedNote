package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品详情
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindProductDetailRspVO {

    /**
     * 商品 SPU ID
     */
    private Long spuId;

    /**
     * SPU 编码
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
     * 商品分类名称（末级分类）
     */
    private String categoryName;

    /**
     * 商品分类路径，如：美妆个护 > 护肤 > 敏肌修护
     */
    private String categoryPath;

    /**
     * 品牌 ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 品牌 logo
     */
    private String brandLogo;

    /**
     * 主图
     */
    private String mainImage;

    /**
     * 轮播图
     */
    private List<String> carouselImages;

    /**
     * 详情展示图
     */
    private List<String> detailImages;

    /**
     * 最低售价
     */
    private BigDecimal price;

    /**
     * 最高售价
     */
    private BigDecimal maxPrice;

    /**
     * 商品状态：0 草稿，1 待上架，2 已上架，3 已下架，4 已售罄
     */
    private Integer status;

    /**
     * 规格维度及可选值，用于渲染规格选择器
     */
    private List<ProductSpecRspVO> specs;

    /**
     * 商品参数，按属性组归类
     */
    private List<ProductParamGroupRspVO> params;

    /**
     * SKU 列表
     */
    private List<ProductSkuRspVO> skus;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * 商家店铺名称
     */
    private String storeName;

    /**
     * 商家店铺 logo
     */
    private String storeLogo;

    /**
     * 商家店铺简介
     */
    private String storeDesc;

    /**
     * 商家店铺类型：1 个人店，2 企业店，3 旗舰店
     */
    private Integer storeType;

    /**
     * 商家粉丝数
     */
    private Integer storeFansCount;

    /**
     * 商家在售商品数
     */
    private Integer storeProductCount;

    /**
     * 商家店铺评分
     */
    private BigDecimal storeRating;

    /**
     * 商家发货地
     */
    private String storeLocation;
}
