package com.redshop.product.biz.service;

import com.rednote.common.response.Result;
import com.redshop.product.biz.model.vo.UpdateProductCategoryReqVO;

/**
 *
 * @author Jason Feng
 * @since 2026-11-26 22:57
 */
public interface ProductService {

    Result<?> getTopCategories();

    Result<?> getChildrenCategories(Long id);

    Result<?> updateCategories(UpdateProductCategoryReqVO reqVO);

    /**
     * 从 Redis 重新加载商品分类并刷新本实例 L1（供 MQ 广播消费调用）
     */
    void refreshLocalCacheFromRedis();
}
