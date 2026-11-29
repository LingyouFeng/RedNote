package com.redshop.store.api.dto.req;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 根据店铺 ID 集合批量查询商家信息
 *
 * @author Jason Feng
 * @since 2026-11-29 17:40
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindStoresByIdsReqDTO {

    /**
     * 店铺 ID 集合
     */
    private List<Long> ids;
}
