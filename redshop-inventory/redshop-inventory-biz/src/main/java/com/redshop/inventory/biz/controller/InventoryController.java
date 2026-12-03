package com.redshop.inventory.biz.controller;

import com.rednote.common.response.Result;
import com.redshop.inventory.api.dto.req.ConfirmInventoryReqDTO;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.api.dto.req.RollbackInventoryReqDTO;
import com.redshop.inventory.biz.service.InventoryService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 库存接口
 *
 * @author Jason Feng
 * @since 2026-12-02 14:00
 */
@Slf4j
@RestController
@RequestMapping("/inventory/api/v1")
public class InventoryController {

    @Resource
    private InventoryService inventoryService;

    /**
     * 预热某 SKU 的分桶库存（DB -> Redis）
     */
    @GetMapping("/preheat")
    public Result<?> preheat(Long skuId) {
        log.info("==> 预热商品sku库存，skuId:{}", skuId);
        return inventoryService.preheat(skuId);
    }

    /**
     * 查询某 SKU 的可售库存（Redis 分桶求和；未预热会回源 DB 并预热）、已售库存
     */
    @GetMapping("/query")
    public Result<?> query(Long skuId) {
        log.info("==> 查询商品sku库存，skuId:{}", skuId);
        return inventoryService.query(skuId);
    }

    /**
     * 下单预扣库存（批量，失败会补偿回滚本次已扣部分）
     */
    @PostMapping("/prededuct")
    public Result<?> prededuct(@RequestBody @Valid PredeductInventoryReqDTO reqDTO) {
        log.info("==> 收到预扣库存请求, tradeNo: {}, userId: {}, items: {}",
                reqDTO.getTradeNo(), reqDTO.getUserId(), reqDTO.getItems().size());
        return inventoryService.prededuct(reqDTO);
    }

    /**
     * 回滚库存（取消 / 超时 / 退款）
     */
    @PostMapping("/rollback")
    public Result<?> rollback(@RequestBody @Valid RollbackInventoryReqDTO reqDTO) {
        log.info("==> 收到回滚库存请求, tradeNo: {}, bizType: {}, items: {}",
                reqDTO.getTradeNo(), reqDTO.getBizType(), reqDTO.getItems().size());
        return inventoryService.rollback(reqDTO);
    }

    /**
     * 确认库存（支付成功，占用转已售）
     */
    @PostMapping("/confirm")
    public Result<?> confirm(@RequestBody @Valid ConfirmInventoryReqDTO reqDTO) {
        log.info("==> 收到确认库存请求, tradeNo: {}, items: {}", reqDTO.getTradeNo(), reqDTO.getItems().size());
        return inventoryService.confirm(reqDTO);
    }
}
