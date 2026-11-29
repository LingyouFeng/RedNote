package com.redshop.product.biz.rpc;

import com.rednote.common.response.Result;
import com.redshop.store.api.dto.req.FindStoreByIdReqDTO;
import com.redshop.store.api.dto.req.FindStoresByIdsReqDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import com.redshop.store.api.feign.StoreFeignApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商家店铺服务 RPC
 *
 * @author Jason Feng
 * @since 2026-11-29 17:58
 */
@Slf4j
@Component
public class StoreRpcService {

    @Resource
    private StoreFeignApi storeFeignApi;

    /**
     * 查询商家信息
     *
     * @param storeId 店铺 ID
     * @return 商家信息，查询失败返回 null
     */
    public FindStoreRspDTO findById(Long storeId) {
        if (Objects.isNull(storeId) || storeId <= 0) {
            return null;
        }

        FindStoreByIdReqDTO reqDTO = FindStoreByIdReqDTO.builder().id(storeId).build();
        try {
            Result<FindStoreRspDTO> response = storeFeignApi.findById(reqDTO);
            if (Objects.isNull(response) || !response.isSuccess()) {
                log.error("==> 调用商家服务查询店铺信息失败, storeId: {}", storeId);
                return null;
            }
            return response.getData();
        } catch (Exception e) {
            // 商家服务不可用时不影响商品本身的展示
            log.error("==> 调用商家服务查询店铺信息异常, storeId: {}", storeId, e);
            return null;
        }
    }

    /**
     * 批量查询商家信息
     *
     * @param storeIds 店铺 ID 集合
     * @return 商家信息集合，查询失败返回空集合
     */
    public List<FindStoreRspDTO> findByIds(List<Long> storeIds) {
        if (Objects.isNull(storeIds) || storeIds.isEmpty()) {
            return Collections.emptyList();
        }

        FindStoresByIdsReqDTO reqDTO = FindStoresByIdsReqDTO.builder()
                .ids(storeIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList()))
                .build();
        try {
            Result<List<FindStoreRspDTO>> response = storeFeignApi.findByIds(reqDTO);
            if (Objects.isNull(response) || !response.isSuccess() || Objects.isNull(response.getData())) {
                log.error("==> 调用商家服务批量查询店铺信息失败, storeIds: {}", storeIds);
                return Collections.emptyList();
            }
            return response.getData();
        } catch (Exception e) {
            log.error("==> 调用商家服务批量查询店铺信息异常, storeIds: {}", storeIds, e);
            return Collections.emptyList();
        }
    }
}
