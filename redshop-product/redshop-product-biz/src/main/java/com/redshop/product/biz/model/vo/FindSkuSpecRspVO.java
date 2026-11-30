package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 规格矩阵：规格维度 + 全部可售 SKU + 当前选中值
 *
 * @author Jason Feng
 * @since 2026-11-30 10:35
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindSkuSpecRspVO {

    /**
     * 当前 SKU ID
     */
    private Long skuId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 商品标题
     */
    private String title;

    /**
     * 商品图片
     */
    private String image;

    /**
     * 当前 SKU 价格
     */
    private BigDecimal price;

    /**
     * 当前 SKU 状态
     */
    private Integer skuStatus;

    /**
     * SPU 状态
     */
    private Integer spuStatus;

    /**
     * 当前选中值的 attrValId 集合（前端用来回显高亮）
     */
    private List<Long> selectedAttrValIds;

    /**
     * 规格维度
     */
    private List<SpecGroup> specs;

    /**
     * 该 SPU 下全部可售 SKU（前端联动选择、实时算价）
     */
    private List<SkuOption> skus;

    /**
     * 规格维度，如「颜色」
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SpecGroup {

        /**
         * 属性 ID
         */
        private Long attrId;

        /**
         * 规格名称
         */
        private String attrName;

        /**
         * 该维度的可选值
         */
        private List<SpecValue> values;
    }

    /**
     * 规格可选值
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SpecValue {

        /**
         * 属性值 ID
         */
        private Long attrValId;

        /**
         * 属性值
         */
        private String value;
    }

    /**
     * 一个可售 SKU
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkuOption {

        /**
         * SKU ID
         */
        private Long skuId;

        /**
         * 售价
         */
        private BigDecimal price;

        /**
         * SKU 图片
         */
        private String image;

        /**
         * SKU 状态
         */
        private Integer status;

        /**
         * 该 SKU 的规格取值（attrValId）
         */
        private List<Long> attrValIds;
    }
}
