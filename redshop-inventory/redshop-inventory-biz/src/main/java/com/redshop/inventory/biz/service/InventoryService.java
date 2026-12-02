package com.redshop.inventory.biz.service;

import com.rednote.common.response.Result;
import com.redshop.inventory.biz.model.vo.PredeductInventoryReqVO;

/**
 *
 * @author Jason Feng
 * @since 2026-12-01 22:24
 */
public interface InventoryService {

    Result<?> preheat(Long skuId);

    Result<?> query(Long skuId);

    Result<?> prededuct(PredeductInventoryReqVO reqVO);
}
