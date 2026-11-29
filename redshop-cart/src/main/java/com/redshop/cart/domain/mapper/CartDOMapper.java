package com.redshop.cart.domain.mapper;

import com.redshop.cart.domain.dataobject.CartDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 购物车 Mapper
 *
 * @author Jason Feng
 * @since 2026-11-29 18:26
 */
@Mapper
public interface CartDOMapper {

    /**
     * 异步落库：按「最终数量」覆盖写入（不累加），供 MQ 消费者使用
     *
     * @param userId   用户 ID
     * @param storeId  商家店铺 ID
     * @param spuId    SPU ID
     * @param skuId    SKU ID
     * @param quantity 操作后的最终数量
     * @return 影响行数
     */
    int upsertQuantity(@Param("userId") Long userId,
                       @Param("storeId") Long storeId,
                       @Param("spuId") Long spuId,
                       @Param("skuId") Long skuId,
                       @Param("quantity") Integer quantity);

    /**
     * 查询用户购物车（未删除）
     *
     * @param userId 用户 ID
     * @return 购物车项
     */
    List<CartDO> selectByUserId(@Param("userId") Long userId);

    /**
     * 更新某个 SKU 的购买数量
     *
     * @param userId   用户 ID
     * @param skuId    SKU ID
     * @param quantity 新数量
     * @return 影响行数
     */
    int updateQuantity(@Param("userId") Long userId,
                       @Param("skuId") Long skuId,
                       @Param("quantity") int quantity);

    /**
     * 批量删除购物车项（软删除）
     *
     * @param userId 用户 ID
     * @param skuIds SKU ID 集合
     * @return 影响行数
     */
    int deleteByUserIdAndSkuIds(@Param("userId") Long userId,
                                @Param("skuIds") List<Long> skuIds);

    /**
     * 清空购物车（软删除）
     *
     * @param userId 用户 ID
     * @return 影响行数
     */
    int deleteAllByUserId(@Param("userId") Long userId);

    /**
     * 统计购物车商品件数
     *
     * @param userId 用户 ID
     * @return 件数合计
     */
    int sumQuantityByUserId(@Param("userId") Long userId);
}
