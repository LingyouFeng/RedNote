package com.redshop.product.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品参数（基础属性），按属性组归类，非表实体，仅用于详情页聚合查询结果映射
 *
 * @author Jason Feng
 * @since 2026-11-29 15:32
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductParamDO {

    /**
     * 属性组 ID
     */
    private Long groupId;

    /**
     * 属性组名称
     */
    private String groupName;

    /**
     * 属性 ID
     */
    private Long attrId;

    /**
     * 属性名称
     */
    private String attrName;

    /**
     * 属性值
     */
    private String attrVal;
}
