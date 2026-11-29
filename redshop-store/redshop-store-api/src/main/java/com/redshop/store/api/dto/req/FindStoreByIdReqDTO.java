package com.redshop.store.api.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 根据店铺 ID 查询商家信息
 *
 * @author Jason Feng
 * @since 2026-11-29 17:40
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindStoreByIdReqDTO {

    /**
     * 店铺 ID
     */
    @NotNull(message = "店铺 ID 不能为空")
    private Long id;
}
