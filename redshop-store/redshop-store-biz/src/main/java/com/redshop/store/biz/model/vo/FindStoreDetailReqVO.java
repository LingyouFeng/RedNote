package com.redshop.store.biz.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询商家信息
 *
 * @author Jason Feng
 * @since 2026-11-29 17:48
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindStoreDetailReqVO {

    /**
     * 店铺 ID
     */
    @NotNull(message = "店铺 ID 不能为空")
    private Long storeId;
}
