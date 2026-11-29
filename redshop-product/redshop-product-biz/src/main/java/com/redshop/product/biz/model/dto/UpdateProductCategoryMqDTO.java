package com.redshop.product.biz.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品分类更新 MQ 消息体
 * <p>
 * 消费端只把它当作“分类数据已变更”的通知，具体数据以 Redis 为准，避免消息乱序导致数据回退。
 *
 * @author Jason Feng
 * @since 2026-11-28 22:05
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UpdateProductCategoryMqDTO {

    /**
     * 分类 ID
     */
    private Long id;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 分类图片
     */
    private String image;

    /**
     * 分类顺序
     */
    private Integer sort;
}
