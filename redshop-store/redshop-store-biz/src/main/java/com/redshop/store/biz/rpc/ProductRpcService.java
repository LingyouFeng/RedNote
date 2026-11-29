package com.redshop.store.biz.rpc;

import com.rednote.common.response.Result;
import com.redshop.product.api.dto.req.FindStoreProductPageListReqDTO;
import com.redshop.product.api.dto.resp.FindStoreProductPageRspDTO;
import com.redshop.product.api.feign.ProductFeignApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 商品服务 RPC
 *
 * @author Jason Feng
 * @since 2026-11-29 17:50
 */
@Slf4j
@Component
public class ProductRpcService {

    @Resource
    private ProductFeignApi productFeignApi;

    /**
     * 分页查询某个商家店铺下的商品
     *
     * @param storeId  店铺 ID
     * @param pageNo   页码
     * @param pageSize 每页条数
     * @return 商品分页数据，调用失败返回 null
     */
    public FindStoreProductPageRspDTO findStoreProductPageList(Long storeId, int pageNo, int pageSize) {
        FindStoreProductPageListReqDTO reqDTO = FindStoreProductPageListReqDTO.builder()
                .storeId(storeId)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();

        try {
            Result<FindStoreProductPageRspDTO> response = productFeignApi.findStoreProductList(reqDTO);
            if (Objects.isNull(response) || !response.isSuccess()) {
                log.error("==> 调用商品服务分页查询商家商品失败, storeId: {}", storeId);
                return null;
            }
            return response.getData();
        } catch (Exception e) {
            log.error("==> 调用商品服务分页查询商家商品异常, storeId: {}", storeId, e);
            return null;
        }
    }
}
