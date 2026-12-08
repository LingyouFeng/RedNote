package com.redshop.product.biz.controller;

import com.rednote.common.response.PageResult;
import com.rednote.common.response.Result;
import com.redshop.product.api.dto.req.FindCartSkuListReqDTO;
import com.redshop.product.api.dto.req.FindStoreProductPageListReqDTO;
import com.redshop.product.api.dto.resp.CartSkuRspDTO;
import com.redshop.product.api.dto.resp.FindStoreProductPageRspDTO;
import com.redshop.product.biz.model.vo.FindProductDetailReqVO;
import com.redshop.product.biz.model.vo.FindProductDetailRspVO;
import com.redshop.product.biz.model.vo.FindProductPageListReqVO;
import com.redshop.product.biz.model.vo.FindProductPageListRspVO;
import com.redshop.product.biz.model.vo.FindSkuSpecReqVO;
import com.redshop.product.biz.model.vo.FindSkuSpecRspVO;
import com.redshop.product.biz.model.vo.UpdateProductCategoryReqVO;
import com.redshop.product.biz.service.ProductService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商品控制器类
 *
 * @author Jason Feng
 * @since 2026-11-26 22:55
 */
@Slf4j
@RestController
@RequestMapping("/product/api/v1")
public class ProductController {

    @Resource
    private ProductService productService;

    @GetMapping(value = "/categories/top")
    public Result<?> getTopCategories() {
        return productService.getTopCategories();
    }

    @GetMapping(value = "/categories/children/{id}")
    public Result<?> getChildrenCategories(@PathVariable Long id) {
        return productService.getChildrenCategories(id);
    }

    @PostMapping(value = "/categories/update")
    public Result<?> updateCategories(@RequestBody @Valid UpdateProductCategoryReqVO reqVO) {
        return productService.updateCategories(reqVO);
    }

    /**
     * 查询商品推荐列表
     *
     * @param reqVO categoryId 可选、pageNo 从 1 开始
     */
    @GetMapping(value = "/recommend/list")
    public PageResult<FindProductPageListRspVO> findRecommendProductList(@Valid FindProductPageListReqVO reqVO) {
        return productService.findRecommendProductList(reqVO);
    }

    /**
     * 查询商品详情
     *
     * @param reqVO 商品 SPU ID
     */
    @GetMapping(value = "/detail")
    public Result<FindProductDetailRspVO> findProductDetail(@Valid FindProductDetailReqVO reqVO) {
        return productService.findProductDetail(reqVO);
    }

    /**
     * 分页查询某个商家店铺下的商品（供商家服务 RPC 调用）
     */
    @PostMapping(value = "/store/product/list")
    public Result<FindStoreProductPageRspDTO> findStoreProductList(@RequestBody @Valid FindStoreProductPageListReqDTO reqDTO) {
        return productService.findStoreProductList(reqDTO);
    }

    /**
     * 根据 SKU ID 集合批量查询商品信息（供购物车服务 RPC 调用）
     */
    @PostMapping(value = "/cart/sku/list")
    public Result<List<CartSkuRspDTO>> findCartSkuList(@RequestBody FindCartSkuListReqDTO reqDTO) {
        return productService.findCartSkuList(reqDTO);
    }

    /**
     * 查询 SKU 的规格矩阵（商品详情页 / 购物车点属性标签弹规格页）
     */
    @GetMapping(value = "/sku/spec")
    public Result<FindSkuSpecRspVO> findSkuSpec(@Valid FindSkuSpecReqVO reqVO) {
        return productService.findSkuSpec(reqVO);
    }
}
