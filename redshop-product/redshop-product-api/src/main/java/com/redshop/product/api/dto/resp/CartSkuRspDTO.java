package com.redshop.product.api.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车所需的商品信息（以 SKU 为维度）
 *
 * @author Jason Feng
 * @since 2026-11-29 18:20
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CartSkuRspDTO {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 商家店铺 ID
     */
    private Long storeId;

    /**
     * SKU 编码
     */
    private String skuCode;

    /**
     * SKU 图片
     */
    private String skuImage;

    /**
     * 售价
     */
    private BigDecimal price;

    /**
     * SKU 状态：0 草稿，1 待上架，2 已上架，3 已下架，4 已售罄
     */
    private Integer skuStatus;

    /**
     * SKU 是否已删除
     */
    private Boolean skuDeleted;

    /**
     * 商品标题
     */
    private String spuTitle;

    /**
     * 商品主图
     */
    private String mainImage;

    /**
     * SPU 状态：0 草稿，1 待上架，2 已上架，3 已下架，4 已售罄
     */
    private Integer spuStatus;

    /**
     * SPU 是否已删除
     */
    private Boolean spuDeleted;

    /**
     * 规格文案，如：颜色:雾霾蓝 / 尺码:M
     */
    private String specText;

    /**
     * 该 SKU 的规格组合（属性 + 属性值），购物车用来渲染标签、回显选中项
     */
    private List<CartSkuAttrDTO> attrs;
}
