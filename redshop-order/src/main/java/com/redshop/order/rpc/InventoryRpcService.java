package com.redshop.order.rpc;

import com.rednote.common.enums.GlobalResultCodeEnum;
import com.rednote.common.response.Result;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.api.feign.InventoryFeignApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 库存服务 RPC
 * <p>
 * 只保留预扣（下单需要同步结果）；支付确认 / 回滚改由库存变更消息完成。
 *
 * @author Jason Feng
 * @since 2026-12-02 17:10
 */
@Slf4j
@Component
public class InventoryRpcService {

    @Resource
    private InventoryFeignApi inventoryFeignApi;

    /**
     * 预扣库存
     */
    public Result<?> prededuct(String tradeNo, Long userId, List<InventoryItemReqDTO> items) {
        try {
            Result<?> response = inventoryFeignApi.prededuct(
                    PredeductInventoryReqDTO.builder()
                            .tradeNo(tradeNo)
                            .userId(userId)
                            .items(items)
                            .build());
            if (Objects.isNull(response)) {
                log.error("==> 调用库存服务预扣返回为空, tradeNo: {}", tradeNo);
                return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR, "库存服务无响应");
            }
            if (!response.isSuccess()) {
                log.warn("==> 调用库存服务预扣失败, tradeNo: {}, message: {}", tradeNo, response.getMessage());
            }
            return response;
        } catch (Exception e) {
            log.error("==> 调用库存服务预扣异常, tradeNo: {}", tradeNo, e);
            return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR, "库存服务调用异常");
        }
    }
}
