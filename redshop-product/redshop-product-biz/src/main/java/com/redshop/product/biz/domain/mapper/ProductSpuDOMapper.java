package com.redshop.product.biz.domain.mapper;

import com.redshop.product.biz.domain.dataobject.ProductSpuDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品 SPU Mapper
 *
 * @author Jason Feng
 * @since 2026-11-29 15:35
 */
@Mapper
public interface ProductSpuDOMapper {

    ProductSpuDO selectByPrimaryKey(Long id);

    /**
     * 统计已上架商品的推荐列表总数
     *
     * @param categoryIds 商品分类 ID 集合，为空则不限分类
     * @return 总数
     */
    int selectTotalCount(@Param("categoryIds") List<Long> categoryIds);

    /**
     * 分页查询已上架商品的推荐列表，按主键升序
     *
     * @param categoryIds 商品分类 ID 集合，为空则不限分类
     * @param offset      偏移量
     * @param pageSize    每页数量
     * @return 商品 SPU 列表
     */
    List<ProductSpuDO> selectPageList(@Param("categoryIds") List<Long> categoryIds,
                                      @Param("offset") long offset,
                                      @Param("pageSize") long pageSize);
}
