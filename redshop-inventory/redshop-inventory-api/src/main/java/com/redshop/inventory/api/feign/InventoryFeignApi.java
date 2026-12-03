package com.redshop.inventory.api.feign;

import com.rednote.common.response.Result;
import com.redshop.inventory.api.constant.ApiConstants;
import com.redshop.inventory.api.dto.req.ConfirmInventoryReqDTO;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.api.dto.req.RollbackInventoryReqDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 库存服务 Feign 接口，供订单等下游服务调用
 *
 * @author Jason Feng
 * @since 2026-12-02 16:10
 */
@FeignClient(name = ApiConstants.SERVICE_NAME)
public interface InventoryFeignApi {

    String PREFIX = "/inventory/api/v1";

    /**
     * 下单预扣库存（Redis 分桶扣减，DB 异步落账）
     *
     * @param reqDTO 预扣请求
     * @return 预扣结果：success=false 且 message 说明哪个商品库存不足
     */
    @PostMapping(value = PREFIX + "/prededuct")
    Result<?> prededuct(@RequestBody PredeductInventoryReqDTO reqDTO);

    /**
     * 回滚库存（取消 / 超时 / 退款）
     *
     * @param reqDTO 回滚请求
     * @return 回滚结果
     */
    @PostMapping(value = PREFIX + "/rollback")
    Result<?> rollback(@RequestBody RollbackInventoryReqDTO reqDTO);

    /**
     * 确认库存（支付成功，占用转已售）
     *
     * @param reqDTO 确认请求
     * @return 确认结果
     */
    @PostMapping(value = PREFIX + "/confirm")
    Result<?> confirm(@RequestBody ConfirmInventoryReqDTO reqDTO);
}
