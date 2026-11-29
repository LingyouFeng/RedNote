package com.redshop.product.biz.domain.mapper;

import com.redshop.product.biz.domain.dataobject.ProductParamDO;
import com.redshop.product.biz.domain.dataobject.ProductSkuSpecDO;
import com.redshop.product.biz.domain.dataobject.ProductSpecDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品属性 Mapper
 * <p>
 * 商品详情页的规格维度、SKU 规格组合、商品参数都基于属性相关表聚合查询得到。
 *
 * @author Jason Feng
 * @since 2026-11-29 15:35
 */
@Mapper
public interface ProductAttributeDOMapper {

    /**
     * 查询 SPU 的规格维度及可选值（属性组类别为「销售属性」）
     *
     * @param spuId SPU ID
     * @return 规格维度与可选值
     */
    List<ProductSpecDO> selectSpecsBySpuId(@Param("spuId") Long spuId);

    /**
     * 查询 SPU 下各 SKU 的规格组合
     *
     * @param spuId SPU ID
     * @return SKU 规格组合
     */
    List<ProductSkuSpecDO> selectSkuSpecsBySpuId(@Param("spuId") Long spuId);

    /**
     * 查询 SPU 的商品参数（属性组类别非「销售属性」）
     *
     * @param spuId SPU ID
     * @return 商品参数
     */
    List<ProductParamDO> selectParamsBySpuId(@Param("spuId") Long spuId);

    /**
     * 根据 SKU ID 集合批量查询 SKU 的规格组合（购物车展示规格文案）
     *
     * @param skuIds SKU ID 集合
     * @return SKU 规格组合
     */
    List<ProductSkuSpecDO> selectSkuSpecsBySkuIds(@Param("skuIds") List<Long> skuIds);
}
