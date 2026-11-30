package com.redshop.product.biz.service;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.product.api.dto.req.FindCartSkuListReqDTO;
import com.redshop.product.api.dto.req.FindStoreProductPageListReqDTO;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.product.api.dto.resp.FindStoreProductPageRspDTO;
import com.redshop.product.biz.model.vo.FindProductDetailReqVO;
import com.redshop.product.biz.model.vo.FindProductDetailRspVO;
import com.redshop.product.biz.model.vo.FindProductPageListReqVO;
import com.redshop.product.biz.model.vo.FindProductPageListRspVO;
import com.redshop.product.biz.model.vo.FindSkuSpecReqVO;
import com.redshop.product.biz.model.vo.FindSkuSpecRspVO;
import com.redshop.product.biz.model.vo.UpdateProductCategoryReqVO;

import java.util.List;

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
     * 分页查询某个商家店铺下的商品（供商家服务 RPC 调用）
     *
     * @param reqDTO 店铺 ID + 分页参数
     * @return 商品分页数据
     */
    Result<FindStoreProductPageRspDTO> findStoreProductList(FindStoreProductPageListReqDTO reqDTO);

    /**
     * 根据 SKU ID 集合批量查询商品信息（供购物车服务 RPC 调用）
     *
     * @param reqDTO SKU ID 集合
     * @return 商品信息集合
     */
    Result<List<CartSkuRspDTO>> findCartSkuList(FindCartSkuListReqDTO reqDTO);

    /**
     * 根据 SKU ID 查询规格矩阵（商品详情页 / 购物车点属性标签弹规格页）
     *
     * @param reqVO SKU ID
     * @return 规格维度 + 全部可售 SKU + 当前选中值
     */
    Result<FindSkuSpecRspVO> findSkuSpec(FindSkuSpecReqVO reqVO);

    /**
     * 从 Redis 重新加载商品分类并刷新本实例 L1（供 MQ 广播消费调用）
     */
    void refreshLocalCacheFromRedis();
}
