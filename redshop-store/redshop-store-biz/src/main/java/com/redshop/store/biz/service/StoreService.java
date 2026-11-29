package com.redshop.store.biz.service;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.store.api.dto.req.FindStoreByIdReqDTO;
import com.redshop.store.api.dto.req.FindStoresByIdsReqDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import com.redshop.store.biz.model.vo.FindStoreDetailReqVO;
import com.redshop.store.biz.model.vo.FindStoreProductPageListReqVO;
import com.redshop.store.biz.model.vo.FindStoreProductRspVO;
import com.redshop.store.biz.model.vo.FindStoreRspVO;

import java.util.List;

/**
 * 商家店铺服务
 *
 * @author Jason Feng
 * @since 2026-11-29 17:51
 */
public interface StoreService {

    /**
     * 查询商家信息
     *
     * @param reqVO 店铺 ID
     * @return 商家信息
     */
    Result<FindStoreRspVO> findStoreDetail(FindStoreDetailReqVO reqVO);

    /**
     * 分页查询商家所有商品
     *
     * @param reqVO 店铺 ID + 分页参数
     * @return 商品分页数据
     */
    PageResult<FindStoreProductRspVO> findStoreProductPageList(FindStoreProductPageListReqVO reqVO);

    /**
     * 根据店铺 ID 查询商家信息（RPC 调用）
     *
     * @param reqDTO 店铺 ID
     * @return 商家信息，不存在时 data 为 null
     */
    Result<FindStoreRspDTO> findStoreById(FindStoreByIdReqDTO reqDTO);

    /**
     * 批量查询商家信息（RPC 调用）
     *
     * @param reqDTO 店铺 ID 集合
     * @return 商家信息集合
     */
    Result<List<FindStoreRspDTO>> findStoreByIds(FindStoresByIdsReqDTO reqDTO);
}
