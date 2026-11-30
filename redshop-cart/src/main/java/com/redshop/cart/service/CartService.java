package com.redshop.cart.service;

import com.rednote.common.response.Result;
import com.redshop.cart.model.vo.AddCartReqVO;
import com.redshop.cart.model.vo.DeleteCartReqVO;
import com.redshop.cart.model.vo.FindCartRspVO;
import com.redshop.cart.model.vo.UpdateCartQuantityReqVO;
import com.redshop.cart.model.vo.UpdateCartSkuReqVO;

/**
 * 购物车服务
 *
 * @author Jason Feng
 * @since 2026-11-29 17:35
 */
public interface CartService {

    /**
     * 加入购物车（已存在则数量累加）
     *
     * @param reqVO SKU ID + 数量
     * @return 响应结果
     */
    Result<?> addCart(AddCartReqVO reqVO);

    /**
     * 查询当前用户购物车（按店铺分组）
     *
     * @return 购物车数据
     */
    Result<FindCartRspVO> findCart();

    /**
     * 修改购物车中某个 SKU 的购买数量
     *
     * @param reqVO SKU ID + 新数量
     * @return 响应结果
     */
    Result<?> updateQuantity(UpdateCartQuantityReqVO reqVO);

    /**
     * 删除购物车商品（支持批量）
     *
     * @param reqVO SKU ID 集合
     * @return 响应结果
     */
    Result<?> deleteCart(DeleteCartReqVO reqVO);

    /**
     * 清空购物车
     *
     * @return 响应结果
     */
    Result<?> clearCart();

    /**
     * 查询购物车商品件数（角标）
     *
     * @return 件数
     */
    Result<Integer> getCartCount();

    /**
     * 修改购物车商品的规格（同 SPU 内换 SKU，保留数量）
     * <p>
     * 弹规格页所需的「规格维度 + 可选值 + 全部 SKU」在商品服务：
     * GET /product/sku/spec?skuId=xxx
     *
     * @param reqVO 原 SKU ID + 新 SKU ID
     * @return 响应结果
     */
    Result<?> updateCartSku(UpdateCartSkuReqVO reqVO);
}
