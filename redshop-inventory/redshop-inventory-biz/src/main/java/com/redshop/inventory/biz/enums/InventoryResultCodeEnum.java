package com.redshop.inventory.biz.enums;

import com.rednote.common.exception.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 * @author Jason Feng
 * @since 2026-02-07 16:18
 */
@Getter
@AllArgsConstructor
public enum InventoryResultCodeEnum implements BaseExceptionInterface {

    // ----------- 业务异常状态码 -----------
    INVENTORY_NOT_EXIST(20001, "库存信息不存在"),
    PREHEAT_ALREADY_DONE(20002, "该 SKU 已完成预热，请勿重复操作"),
    INVENTORY_IS_EMPTY(20003, "库存已售空"),
    INVENTORY_PREDEDUCT_FAIL(20004, "库存预扣失败"),
    ;

    private final Integer code;
    private final String message;
}