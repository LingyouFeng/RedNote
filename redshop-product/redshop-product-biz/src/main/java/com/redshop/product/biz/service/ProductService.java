package com.redshop.product.biz.service;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.product.biz.model.vo.FindProductDetailReqVO;
import com.redshop.product.biz.model.vo.FindProductDetailRspVO;
import com.redshop.product.biz.model.vo.FindProductPageListReqVO;
import com.redshop.product.biz.model.vo.FindProductPageListRspVO;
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
     * 分页查询商品推荐列表
     *
     * @param reqVO 查询条件
     * @return 商品卡片分页数据
     */
    PageResult<FindProductPageListRspVO> findRecommendProductList(FindProductPageListReqVO reqVO);

    /**
     * 查询商品详情
     *
     * @param reqVO 查询条件
     * @return 商品详情
     */
    Result<FindProductDetailRspVO> findProductDetail(FindProductDetailReqVO reqVO);

    /**
     * 从 Redis 重新加载商品分类并刷新本实例 L1（供 MQ 广播消费调用）
     */
    void refreshLocalCacheFromRedis();
}
