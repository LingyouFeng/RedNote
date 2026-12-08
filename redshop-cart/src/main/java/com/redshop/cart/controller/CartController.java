package com.redshop.cart.controller;

import com.rednote.common.response.Result;
import com.redshop.cart.model.vo.AddCartReqVO;
import com.redshop.cart.model.vo.DeleteCartReqVO;
import com.redshop.cart.model.vo.FindCartRspVO;
import com.redshop.cart.model.vo.UpdateCartQuantityReqVO;
import com.redshop.cart.model.vo.UpdateCartSkuReqVO;
import com.redshop.cart.service.CartService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 购物车控制器
 *
 * @author Jason Feng
 * @since 2026-11-29 17:33
 */
@Slf4j
@RestController
@RequestMapping("/cart/api/v1")
public class CartController {

    @Resource
    private CartService cartService;

    /**
     * 加入购物车
     */
    @PostMapping(value = "/add")
    public Result<?> addCart(@RequestBody @Valid AddCartReqVO reqVO) {
        return cartService.addCart(reqVO);
    }

    /**
     * 查询购物车（按店铺分组）
     */
    @GetMapping(value = "/list")
    public Result<FindCartRspVO> findCart() {
        return cartService.findCart();
    }

    /**
     * 查询购物车商品件数（角标）
     */
    @GetMapping(value = "/count")
    public Result<Integer> getCartCount() {
        return cartService.getCartCount();
    }

    /**
     * 修改购物车商品数量
     */
    @PostMapping(value = "/quantity/update")
    public Result<?> updateQuantity(@RequestBody @Valid UpdateCartQuantityReqVO reqVO) {
        return cartService.updateQuantity(reqVO);
    }

    /**
     * 删除购物车商品（支持批量）
     */
    @PostMapping(value = "/delete")
    public Result<?> deleteCart(@RequestBody @Valid DeleteCartReqVO reqVO) {
        return cartService.deleteCart(reqVO);
    }

    /**
     * 清空购物车
     */
    @PostMapping(value = "/clear")
    public Result<?> clearCart() {
        return cartService.clearCart();
    }

    /**
     * 修改购物车商品的规格（同 SPU 内换 SKU）
     * <p>
     * 弹规格页的数据（规格维度 / 可选值 / 全部 SKU）由商品服务提供：
     * GET /product/api/v1/sku/spec?skuId=xxx
     */
    @PostMapping(value = "/attr/update")
    public Result<?> updateCartSku(@RequestBody @Valid UpdateCartSkuReqVO reqVO) {
        return cartService.updateCartSku(reqVO);
    }
}
