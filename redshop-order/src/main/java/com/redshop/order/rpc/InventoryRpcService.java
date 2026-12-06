package com.redshop.order.rpc;

import com.rednote.common.enums.GlobalResultCodeEnum;
import com.rednote.common.response.Result;
import com.redshop.inventory.api.dto.req.ConfirmInventoryReqDTO;
import com.redshop.inventory.api.dto.req.InventoryItemReqDTO;
import com.redshop.inventory.api.dto.req.PredeductInventoryReqDTO;
import com.redshop.inventory.api.dto.req.RollbackInventoryReqDTO;
import com.redshop.inventory.api.feign.InventoryFeignApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 库存服务 RPC
 * <p>
 * 统一降级策略：RPC 异常不直接抛给调用方，返回 success=false 的 Result，由业务决定后续处理。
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

    /**
     * 回滚库存
     *
     * @param bizType 3 取消，4 超时，5 退款
     */
    public Result<?> rollback(String tradeNo, Long userId, Integer bizType, List<InventoryItemReqDTO> items) {
        try {
            Result<?> response = inventoryFeignApi.rollback(
                    RollbackInventoryReqDTO.builder()
                            .tradeNo(tradeNo)
                            .userId(userId)
                            .bizType(bizType)
                            .items(items)
                            .build());
            if (Objects.isNull(response)) {
                log.error("==> 调用库存服务回滚返回为空, tradeNo: {}, bizType: {}", tradeNo, bizType);
                return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR, "库存服务无响应");
            }
            if (!response.isSuccess()) {
                log.error("==> 调用库存服务回滚失败, tradeNo: {}, bizType: {}, message: {}",
                        tradeNo, bizType, response.getMessage());
            }
            return response;
        } catch (Exception e) {
            log.error("==> 调用库存服务回滚异常, tradeNo: {}, bizType: {}", tradeNo, bizType, e);
            return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR, "库存服务调用异常");
        }
    }

    /**
     * 确认库存（支付成功）
     */
    public Result<?> confirm(String tradeNo, Long userId, List<InventoryItemReqDTO> items) {
        try {
            Result<?> response = inventoryFeignApi.confirm(
                    ConfirmInventoryReqDTO.builder()
                            .tradeNo(tradeNo)
                            .userId(userId)
                            .items(items)
                            .build());
            if (Objects.isNull(response)) {
                log.error("==> 调用库存服务确认返回为空, tradeNo: {}", tradeNo);
                return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR, "库存服务无响应");
            }
            if (!response.isSuccess()) {
                log.error("==> 调用库存服务确认失败, tradeNo: {}, message: {}", tradeNo, response.getMessage());
            }
            return response;
        } catch (Exception e) {
            log.error("==> 调用库存服务确认异常, tradeNo: {}", tradeNo, e);
            return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR, "库存服务调用异常");
        }
    }
}
