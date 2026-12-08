package com.redshop.store.biz.controller;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.store.api.dto.req.FindStoreByIdReqDTO;
import com.redshop.store.api.dto.req.FindStoresByIdsReqDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import com.redshop.store.biz.model.vo.FindStoreDetailReqVO;
import com.redshop.store.biz.model.vo.FindStoreProductPageListReqVO;
import com.redshop.store.biz.model.vo.FindStoreProductRspVO;
import com.redshop.store.biz.model.vo.FindStoreRspVO;
import com.redshop.store.biz.service.StoreService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商家店铺控制器
 *
 * @author Jason Feng
 * @since 2026-11-29 17:53
 */
@Slf4j
@RestController
@RequestMapping("/store/api/v1")
public class StoreController {

    @Resource
    private StoreService storeService;

    /**
     * 查询商家信息
     *
     * @param reqVO 店铺 ID
     */
    @GetMapping(value = "/detail")
    public Result<FindStoreRspVO> findStoreDetail(@Valid FindStoreDetailReqVO reqVO) {
        return storeService.findStoreDetail(reqVO);
    }

    /**
     * 分页查询商家所有商品
     *
     * @param reqVO 店铺 ID + 分页参数
     */
    @GetMapping(value = "/product/list")
    public PageResult<FindStoreProductRspVO> findStoreProductPageList(@Valid FindStoreProductPageListReqVO reqVO) {
        return storeService.findStoreProductPageList(reqVO);
    }

    /**
     * 根据店铺 ID 查询商家信息（供其他服务 RPC 调用）
     */
    @PostMapping(value = "/findById")
    public Result<FindStoreRspDTO> findById(@RequestBody @Valid FindStoreByIdReqDTO reqDTO) {
        return storeService.findStoreById(reqDTO);
    }

    /**
     * 批量查询商家信息（供其他服务 RPC 调用）
     */
    @PostMapping(value = "/findByIds")
    public Result<List<FindStoreRspDTO>> findByIds(@RequestBody @Valid FindStoresByIdsReqDTO reqDTO) {
        return storeService.findStoreByIds(reqDTO);
    }
}
