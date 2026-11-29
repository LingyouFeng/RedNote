package com.redshop.product.biz.domain.mapper;

import com.redshop.product.biz.domain.dataobject.ProductSkuDO;
import com.redshop.product.biz.domain.dataobject.ProductSpuPriceDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品 SKU Mapper
 *
 * @author Jason Feng
 * @since 2026-11-29 15:35
 */
@Mapper
public interface ProductSkuDOMapper {

    /**
     * 查询某个 SPU 下可售（已上架/已售罄）的 SKU 列表
     *
     * @param spuId SPU ID
     * @return SKU 列表
     */
    List<ProductSkuDO> selectBySpuId(@Param("spuId") Long spuId);

    /**
     * 按 SPU 批量聚合可售 SKU 的价格区间
     *
     * @param spuIds SPU ID 集合
     * @return 每个 SPU 的最低价、最高价
     */
    List<ProductSpuPriceDO> selectPriceRangeBySpuIds(@Param("spuIds") List<Long> spuIds);

    /**
     * 根据 SKU ID 集合批量查询 SKU（不按状态过滤，购物车需要识别失效商品）
     *
     * @param skuIds SKU ID 集合
     * @return SKU 列表
     */
    List<ProductSkuDO> selectBySkuIds(@Param("skuIds") List<Long> skuIds);
}
