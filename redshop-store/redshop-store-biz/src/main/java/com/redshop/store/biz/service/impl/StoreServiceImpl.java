package com.redshop.store.biz.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.product.api.dto.resp.FindStoreProductItemRspDTO;
import com.redshop.product.api.dto.resp.FindStoreProductPageRspDTO;
import com.redshop.store.api.dto.req.FindStoreByIdReqDTO;
import com.redshop.store.api.dto.req.FindStoresByIdsReqDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import com.redshop.store.biz.domain.dataobject.StoreDO;
import com.redshop.store.biz.domain.mapper.StoreDOMapper;
import com.redshop.store.biz.enums.StoreResultCodeEnum;
import com.redshop.store.biz.model.vo.FindStoreDetailReqVO;
import com.redshop.store.biz.model.vo.FindStoreProductPageListReqVO;
import com.redshop.store.biz.model.vo.FindStoreProductRspVO;
import com.redshop.store.biz.model.vo.FindStoreRspVO;
import com.redshop.store.biz.rpc.ProductRpcService;
import com.redshop.store.biz.service.StoreService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商家店铺服务实现
 *
 * @author Jason Feng
 * @since 2026-11-29 17:52
 */
@Slf4j
@Service
public class StoreServiceImpl implements StoreService {

    /**
     * 商家商品列表默认每页条数
     */
    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * 商家商品列表最大每页条数
     */
    private static final int MAX_PAGE_SIZE = 50;

    @Resource
    private StoreDOMapper storeDOMapper;
    @Resource
    private ProductRpcService productRpcService;

    @Override
    public Result<FindStoreRspVO> findStoreDetail(FindStoreDetailReqVO reqVO) {
        StoreDO storeDO = getAvailableStore(reqVO.getStoreId());

        return Result.success(FindStoreRspVO.builder()
                .storeId(storeDO.getId())
                .storeName(storeDO.getStoreName())
                .storeLogo(storeDO.getStoreLogo())
                .storeDesc(storeDO.getStoreDesc())
                .storeType(storeDO.getStoreType())
                .fansCount(storeDO.getFansCount())
                .productCount(storeDO.getProductCount())
                .rating(storeDO.getRating())
                .location(storeDO.getLocation())
                .build());
    }

    @Override
    public PageResult<FindStoreProductRspVO> findStoreProductPageList(FindStoreProductPageListReqVO reqVO) {
        Long storeId = reqVO.getStoreId();
        int pageNo = Objects.isNull(reqVO.getPageNo()) ? 1 : reqVO.getPageNo();
        int pageSize = Objects.isNull(reqVO.getPageSize()) ? DEFAULT_PAGE_SIZE : reqVO.getPageSize();
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }

        // 店铺不存在/已停业时直接抛业务异常，避免打出无意义的商品查询
        getAvailableStore(storeId);

        FindStoreProductPageRspDTO page = productRpcService.findStoreProductPageList(storeId, pageNo, pageSize);
        if (Objects.isNull(page)) {
            return PageResult.success(Collections.emptyList(), pageNo, 0, pageSize);
        }

        List<FindStoreProductRspVO> productRspVOS = new ArrayList<>();
        if (CollUtil.isNotEmpty(page.getList())) {
            productRspVOS = page.getList().stream()
                    .map(this::toProductRspVO)
                    .collect(Collectors.toList());
        }

        return PageResult.success(productRspVOS, pageNo, page.getTotalCount(), pageSize);
    }

    @Override
    public Result<FindStoreRspDTO> findStoreById(FindStoreByIdReqDTO reqDTO) {
        StoreDO storeDO = storeDOMapper.selectByPrimaryKey(reqDTO.getId());
        if (Objects.isNull(storeDO)) {
            return Result.success(null);
        }
        return Result.success(toRspDTO(storeDO));
    }

    @Override
    public Result<List<FindStoreRspDTO>> findStoreByIds(FindStoresByIdsReqDTO reqDTO) {
        if (Objects.isNull(reqDTO) || CollUtil.isEmpty(reqDTO.getIds())) {
            return Result.success(Collections.emptyList());
        }

        List<Long> ids = reqDTO.getIds().stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(ids)) {
            return Result.success(Collections.emptyList());
        }

        List<FindStoreRspDTO> stores = storeDOMapper.selectByIds(ids).stream()
                .map(this::toRspDTO)
                .collect(Collectors.toList());
        return Result.success(stores);
    }

    /**
     * 查询店铺并校验状态
     */
    private StoreDO getAvailableStore(Long storeId) {
        StoreDO storeDO = Objects.isNull(storeId) ? null : storeDOMapper.selectByPrimaryKey(storeId);
        if (Objects.isNull(storeDO)) {
            throw new BusinessException(StoreResultCodeEnum.STORE_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(storeDO.getIsDisabled())) {
            throw new BusinessException(StoreResultCodeEnum.STORE_DISABLED);
        }
        return storeDO;
    }

    private FindStoreRspDTO toRspDTO(StoreDO storeDO) {
        return FindStoreRspDTO.builder()
                .id(storeDO.getId())
                .storeName(storeDO.getStoreName())
                .storeLogo(storeDO.getStoreLogo())
                .storeDesc(storeDO.getStoreDesc())
                .storeType(storeDO.getStoreType())
                .ownerUserId(storeDO.getOwnerUserId())
                .fansCount(storeDO.getFansCount())
                .productCount(storeDO.getProductCount())
                .rating(storeDO.getRating())
                .location(storeDO.getLocation())
                .build();
    }

    private FindStoreProductRspVO toProductRspVO(FindStoreProductItemRspDTO item) {
        return FindStoreProductRspVO.builder()
                .spuId(item.getSpuId())
                .title(item.getTitle())
                .mainImage(item.getMainImage())
                .price(item.getPrice())
                .maxPrice(item.getMaxPrice())
                .build();
    }
}
