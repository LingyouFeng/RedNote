package com.redshop.inventory.biz.domain.mapper;

import com.redshop.inventory.biz.domain.dataobject.InventoryDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InventoryDOMapper {

    int deleteByPrimaryKey(Long id);

    int insert(InventoryDO record);

    int insertSelective(InventoryDO record);

    InventoryDO selectByPrimaryKey(Long id);

    InventoryDO selectBySkuId(Long skuId);

    int updateByPrimaryKeySelective(InventoryDO record);

    int updateByPrimaryKey(InventoryDO record);
}