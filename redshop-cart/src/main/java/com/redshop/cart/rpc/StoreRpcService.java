package com.redshop.cart.rpc;

import com.rednote.common.response.Result;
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
 * @since 2026-11-29 18:33
 */
@Slf4j
@Component
public class StoreRpcService {

    @Resource
    private StoreFeignApi storeFeignApi;

    /**
     * 批量查询商家信息
     *
     * @param storeIds 店铺 ID 集合
     * @return 商家信息集合，调用失败返回空集合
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
