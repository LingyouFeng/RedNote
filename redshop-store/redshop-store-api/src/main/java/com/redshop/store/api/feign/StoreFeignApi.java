package com.redshop.store.api.feign;

import com.rednote.common.response.Result;
import com.redshop.store.api.constant.ApiConstants;
import com.redshop.store.api.dto.req.FindStoreByIdReqDTO;
import com.redshop.store.api.dto.req.FindStoresByIdsReqDTO;
import com.redshop.store.api.dto.resp.FindStoreRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 商家店铺服务 Feign 接口，供其他服务调用
 *
 * @author Jason Feng
 * @since 2026-11-29 17:40
 */
@FeignClient(name = ApiConstants.SERVICE_NAME)
public interface StoreFeignApi {

    String PREFIX = "/store/api/v1";

    /**
     * 根据店铺 ID 查询商家信息
     *
     * @param findStoreByIdReqDTO 店铺 ID
     * @return 商家信息
     */
    @PostMapping(value = PREFIX + "/findById")
    Result<FindStoreRspDTO> findById(@RequestBody FindStoreByIdReqDTO findStoreByIdReqDTO);

    /**
     * 批量查询商家信息
     *
     * @param findStoresByIdsReqDTO 店铺 ID 集合
     * @return 商家信息集合
     */
    @PostMapping(value = PREFIX + "/findByIds")
    Result<List<FindStoreRspDTO>> findByIds(@RequestBody FindStoresByIdsReqDTO findStoresByIdsReqDTO);
}
