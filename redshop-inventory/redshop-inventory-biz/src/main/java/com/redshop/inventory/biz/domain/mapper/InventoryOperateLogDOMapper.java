package com.redshop.inventory.biz.domain.mapper;

import com.redshop.inventory.biz.domain.dataobject.InventoryOperateLogDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 库存操作流水 Mapper
 *
 * @author Jason Feng
 * @since 2026-12-02 16:20
 */
@Mapper
public interface InventoryOperateLogDOMapper {

    /**
     * 幂等插入：命中唯一键 (biz_no, sku_id, biz_type) 时忽略
     *
     * @param record 流水
     * @return 1 插入成功，0 已存在
     */
    int insertIgnore(InventoryOperateLogDO record);

    /**
     * 按幂等键查询流水
     *
     * @param bizNo   业务单号
     * @param skuId   SKU ID
     * @param bizType 操作类型
     * @return 流水
     */
    InventoryOperateLogDO selectByUnique(@Param("bizNo") String bizNo,
                                         @Param("skuId") Long skuId,
                                         @Param("bizType") Integer bizType);

    /**
     * 更新处理状态
     *
     * @param id     主键
     * @param status 状态
     * @param remark 备注
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status, @Param("remark") String remark);
}
