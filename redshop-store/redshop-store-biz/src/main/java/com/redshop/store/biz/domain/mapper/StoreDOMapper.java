package com.redshop.store.biz.domain.mapper;

import com.redshop.store.biz.domain.dataobject.StoreDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商家店铺 Mapper
 *
 * @author Jason Feng
 * @since 2026-11-29 17:46
 */
@Mapper
public interface StoreDOMapper {

    StoreDO selectByPrimaryKey(Long id);

    /**
     * 批量查询店铺
     *
     * @param ids 店铺 ID 集合
     * @return 店铺列表
     */
    List<StoreDO> selectByIds(@Param("ids") List<Long> ids);
}
