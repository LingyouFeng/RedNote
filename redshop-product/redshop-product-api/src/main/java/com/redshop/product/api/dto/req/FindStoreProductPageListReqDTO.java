package com.redshop.product.api.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分页查询某个商家下的商品
 *
 * @author Jason Feng
 * @since 2026-11-29 17:44
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindStoreProductPageListReqDTO {

    /**
     * 店铺 ID
     */
    @NotNull(message = "店铺 ID 不能为空")
    private Long storeId;

    /**
     * 页码，从 1 开始
     */
    @NotNull(message = "页码不能为空")
    private Integer pageNo;

    /**
     * 每页条数
     */
    private Integer pageSize;
}
