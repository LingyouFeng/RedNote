package com.redshop.product.biz.domain.mapper;

import com.redshop.product.biz.domain.dataobject.ProductBrandDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品品牌 Mapper
 *
 * @author Jason Feng
 * @since 2026-11-29 15:35
 */
@Mapper
public interface ProductBrandDOMapper {

    ProductBrandDO selectByPrimaryKey(Long id);

    /**
     * 批量查询品牌
     *
     * @param ids 品牌 ID 集合
     * @return 品牌列表
     */
    List<ProductBrandDO> selectByIds(@Param("ids") List<Long> ids);
}
