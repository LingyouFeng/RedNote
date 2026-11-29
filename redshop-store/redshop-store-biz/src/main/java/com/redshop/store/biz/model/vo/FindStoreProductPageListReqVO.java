package com.redshop.store.biz.model.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分页查询商家所有商品
 *
 * @author Jason Feng
 * @since 2026-11-29 17:48
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindStoreProductPageListReqVO {

    /**
     * 店铺 ID
     */
    @NotNull(message = "店铺 ID 不能为空")
    private Long storeId;

    /**
     * 页码，从 1 开始
     */
    @NotNull(message = "页码不能为空")
    @Builder.Default
    private Integer pageNo = 1;

    /**
     * 每页条数，默认 10，最大 50
     */
    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 50, message = "每页条数不能大于 50")
    @Builder.Default
    private Integer pageSize = 10;
}
