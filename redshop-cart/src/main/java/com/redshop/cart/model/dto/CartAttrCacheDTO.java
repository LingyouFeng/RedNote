package com.redshop.cart.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 已选规格（Redis Hash cart:{userId}:attr 的 value 是它的 JSON 数组）
 * <p>
 * 改规格时会整条替换，所以单独放一个 Hash，不影响商品信息与数量。
 *
 * @author Jason Feng
 * @since 2026-11-30 10:10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartAttrCacheDTO {

    /**
     * 属性 ID（如颜色）
     */
    private Long attrId;

    /**
     * 属性值 ID（如雾霾蓝）
     */
    private Long attrValId;
}
