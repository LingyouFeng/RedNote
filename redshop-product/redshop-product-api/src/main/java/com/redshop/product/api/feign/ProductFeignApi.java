package com.redshop.product.api.feign;

import com.rednote.common.response.Result;
import com.redshop.product.api.constant.ApiConstants;
import com.redshop.product.api.dto.req.FindCartSkuListReqDTO;
import com.redshop.product.api.dto.req.FindStoreProductPageListReqDTO;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.product.api.dto.resp.FindStoreProductPageRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 商品服务 Feign 接口，供其他服务调用
 *
 * @author Jason Feng
 * @since 2026-11-29 17:44
 */
@FeignClient(name = ApiConstants.SERVICE_NAME)
public interface ProductFeignApi {

    String PREFIX = "/product/api/v1";

    /**
     * 分页查询某个商家店铺下的商品
     *
     * @param reqDTO 店铺 ID + 分页参数
     * @return 商品分页数据
     */
    @PostMapping(value = PREFIX + "/store/product/list")
    Result<FindStoreProductPageRspDTO> findStoreProductList(@RequestBody FindStoreProductPageListReqDTO reqDTO);

    /**
     * 根据 SKU ID 集合批量查询商品信息（购物车使用）
     *
     * @param reqDTO SKU ID 集合
     * @return 商品信息集合
     */
    @PostMapping(value = PREFIX + "/cart/sku/list")
    Result<List<CartSkuRspDTO>> findCartSkuList(@RequestBody FindCartSkuListReqDTO reqDTO);
}
