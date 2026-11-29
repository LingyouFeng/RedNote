package com.redshop.product.api.dto.req;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 根据 SKU ID 集合批量查询商品信息（购物车使用）
 *
 * @author Jason Feng
 * @since 2026-11-29 18:20
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindCartSkuListReqDTO {

    /**
     * SKU ID 集合
     */
    private List<Long> skuIds;
}
