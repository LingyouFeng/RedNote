package com.redshop.inventory.biz.controller;

import com.rednote.common.response.Result;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.biz.service.InventoryService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 库存接口
 * <p>
 * 开放「预热 / 查询 / 预扣」三个接口。
 * 支付确认、取消回滚、超时回滚、退款回滚由订单服务投递库存变更消息，库存服务消费处理。
 *
 * @author Jason Feng
 * @since 2026-02-01 14:00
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
}
