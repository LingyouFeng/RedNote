package com.redshop.product.api.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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
public class FindStoreProductPageRspDTO {

    /**
     * 当前页码
     */
    private long pageNo;

    /**
     * 每页条数
     */
    private long pageSize;

    /**
     * 总数据量
     */
    private long totalCount;

    /**
     * 总页数
     */
    private long totalPage;

    /**
     * 商品列表
     */
    private List<FindStoreProductItemRspDTO> list;
}
