package com.redshop.inventory.api.feign;

import com.rednote.common.response.Result;
import com.redshop.inventory.api.constant.ApiConstants;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 库存服务 Feign 接口，供订单等下游服务调用
 * <p>
 * 只保留预扣（需要同步结果）；支付确认 / 回滚由订单服务投递库存变更消息，不再走 RPC。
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
}
