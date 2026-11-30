package com.redshop.cart.rpc;

import com.rednote.common.response.Result;
import com.redshop.product.api.dto.req.FindCartSkuListReqDTO;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.product.api.feign.ProductFeignApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商品服务 RPC
 *
 * @author Jason Feng
 * @since 2026-11-29 18:33
 */
@Slf4j
@Component
public class ProductRpcService {

    @Resource
    private ProductFeignApi productFeignApi;

    /**
     * 根据 SKU ID 集合批量查询商品信息
     *
     * @param skuIds SKU ID 集合
     * @return 商品信息集合，调用失败返回空集合
     */
    public List<CartSkuRspDTO> findCartSkuList(List<Long> skuIds) {
        if (Objects.isNull(skuIds) || skuIds.isEmpty()) {
            return Collections.emptyList();
        }

        FindCartSkuListReqDTO reqDTO = FindCartSkuListReqDTO.builder()
                .skuIds(skuIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList()))
                .build();
        try {
            Result<List<CartSkuRspDTO>> response = productFeignApi.findCartSkuList(reqDTO);
            if (Objects.isNull(response) || !response.isSuccess() || Objects.isNull(response.getData())) {
                log.error("==> 调用商品服务批量查询商品信息失败, skuIds: {}", skuIds);
                return Collections.emptyList();
            }
            return response.getData();
        } catch (Exception e) {
            log.error("==> 调用商品服务批量查询商品信息异常, skuIds: {}", skuIds, e);
            return Collections.emptyList();
        }
    }

    /**
     * 根据单个 SKU ID 查询商品信息
     *
     * @param skuId SKU ID
     * @return 商品信息，查询不到返回 null
     */
    public CartSkuRspDTO findCartSku(Long skuId) {
        if (Objects.isNull(skuId)) {
            return null;
        }
        return findCartSkuList(Collections.singletonList(skuId)).stream()
                .filter(dto -> Objects.equals(dto.getSkuId(), skuId))
                .findFirst()
                .orElse(null);
    }

}
