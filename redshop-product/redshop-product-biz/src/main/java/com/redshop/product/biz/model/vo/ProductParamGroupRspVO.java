package com.redshop.product.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品参数分组，如「基础属性」
 *
 * @author Jason Feng
 * @since 2026-11-29 15:40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductParamGroupRspVO {

    /**
     * 属性组 ID
     */
    private Long groupId;

    /**
     * 属性组名称
     */
    private String groupName;

    /**
     * 该组下的参数
     */
    private List<ProductParamRspVO> params;
}
