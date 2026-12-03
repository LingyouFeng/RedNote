package com.redshop.inventory.biz.service;

import com.rednote.common.response.Result;
import com.redshop.inventory.api.dto.req.ConfirmInventoryReqDTO;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.api.dto.req.RollbackInventoryReqDTO;

/**
 * 库存服务
 *
 * @author Jason Feng
 * @since 2026-12-01 22:24
 */
public interface InventoryService {

    /**
     * 预热某 SKU 的分桶库存（DB -> Redis）
     */
    Result<?> preheat(Long skuId);

    /**
     * 查询某 SKU 的可售库存（优先 Redis，未预热会回源 DB 并预热）
     */
    Result<?> query(Long skuId);

    /**
     * 批量预扣（下单链路，供订单服务 RPC 调用）
     * <p>
     * 逐 SKU 扣减，任一 SKU 失败则回滚本次已扣成功的部分。
     *
     * @param reqDTO 预扣请求
     * @return 预扣结果，库存不足时 message 里带上 SKU
     */
    Result<?> prededuct(PredeductInventoryReqDTO reqDTO);

    /**
     * 回滚库存（取消 / 超时 / 退款）
     *
     * @param reqDTO 回滚请求
     * @return 回滚结果
     */
    Result<?> rollback(RollbackInventoryReqDTO reqDTO);

    /**
     * 确认库存（支付成功，占用转已售）
     *
     * @param reqDTO 确认请求
     * @return 确认结果
     */
    Result<?> confirm(ConfirmInventoryReqDTO reqDTO);
}
