package com.redshop.product.biz.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询商品推荐列表
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindProductPageListReqVO {

    /**
     * 商品分类 ID，为空则查询全部；支持一级/二级分类，会自动包含其下所有子分类
     */
    private Long categoryId;

    /**
     * 页码，从 1 开始
     */
    @NotNull(message = "页码不能为空")
    @Builder.Default
    private Integer pageNo = 1;
}
