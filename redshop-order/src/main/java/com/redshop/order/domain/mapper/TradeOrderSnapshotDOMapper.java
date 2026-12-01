package com.redshop.order.domain.mapper;

import com.redshop.order.domain.dataobject.TradeOrderSnapshotDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TradeOrderSnapshotDOMapper {

    int deleteByPrimaryKey(Long id);

    int insert(TradeOrderSnapshotDO record);

    int insertSelective(TradeOrderSnapshotDO record);

    TradeOrderSnapshotDO selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TradeOrderSnapshotDO record);

    int updateByPrimaryKeyWithBLOBs(TradeOrderSnapshotDO record);

    int updateByPrimaryKey(TradeOrderSnapshotDO record);
}