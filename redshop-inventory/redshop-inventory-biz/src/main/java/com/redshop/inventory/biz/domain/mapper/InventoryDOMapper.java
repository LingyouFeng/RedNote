package com.redshop.inventory.biz.domain.mapper;

import com.redshop.inventory.biz.domain.dataobject.InventoryDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryDOMapper {

    /**
     * 根据 skuId 查询库存信息
     */
    InventoryDO selectBySkuId(Long skuId);

    /**
     * 预扣落库：可售 -> 占用
     *
     * @return 1 成功，0 可售库存不足
     */
    int deductStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /**
     * 支付确认落库：占用 -> 已售
     *
     * @return 1 成功，0 占用不足
     */
    int confirmStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /**
     * 回滚落库：占用 -> 可售
     *
     * @return 1 成功，0 占用不足
     */
    int rollbackStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /**
     * 退款落库：已售 -> 可售
     *
     * @return 1 成功，0 已售不足
     */
    int refundStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
}