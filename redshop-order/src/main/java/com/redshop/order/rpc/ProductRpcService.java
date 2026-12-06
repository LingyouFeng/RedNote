package com.redshop.order.rpc;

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
 * @since 2026-12-02 17:10
 */
@Slf4j
@Component
public class ProductRpcService {

    @Resource
    private ProductFeignApi productFeignApi;

    /**
     * 批量查询 SKU 商品信息（价格 / 标题 / 图片 / 规格 / 店铺）
     *
     * @param skuIds SKU 集合
     * @return 商品信息，调用失败返回空集合
     */
    public List<CartSkuRspDTO> findCartSkuList(List<Long> skuIds) {
        if (Objects.isNull(skuIds) || skuIds.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            Result<List<CartSkuRspDTO>> response = productFeignApi.findCartSkuList(
                    FindCartSkuListReqDTO.builder()
                            .skuIds(skuIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList()))
                            .build());
            if (Objects.isNull(response) || !response.isSuccess() || Objects.isNull(response.getData())) {
                log.error("==> 调用商品服务批量查询商品失败, skuIds: {}", skuIds);
                return Collections.emptyList();
            }
            return response.getData();
        } catch (Exception e) {
            log.error("==> 调用商品服务批量查询商品异常, skuIds: {}", skuIds, e);
            return Collections.emptyList();
        }
    }
}
