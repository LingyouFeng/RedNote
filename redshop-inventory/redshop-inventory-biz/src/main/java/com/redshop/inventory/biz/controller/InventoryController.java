package com.redshop.inventory.biz.controller;

import com.alibaba.fastjson.JSON;
import com.rednote.common.response.Result;
import com.redshop.inventory.biz.model.vo.PredeductInventoryReqVO;
import com.redshop.inventory.biz.service.InventoryService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 *
 * @author Jason Feng
 * @since 2026-02-01 14:00
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    @Resource
    private InventoryService inventoryService;

    @GetMapping("/preheat")
    public Result<?> preheat(Long skuId) {
        log.info("预热商品sku库存，skuId:{}", skuId);
        return inventoryService.preheat(skuId);
    }

    @GetMapping("/query")
    public Result<?> query(Long skuId) {
        log.info("查询商品sku库存，skuId:{}", skuId);
        return inventoryService.query(skuId);
    }

    @PostMapping("/prededuct")
    public Result<?> prededuct(@RequestBody @Valid PredeductInventoryReqVO reqVO) {
        log.info("预扣减商品sku库存，reqVO:{}", JSON.toJSONString(reqVO));
        return inventoryService.prededuct(reqVO);
    }
}
