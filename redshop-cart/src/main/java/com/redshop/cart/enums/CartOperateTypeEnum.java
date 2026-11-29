package com.redshop.cart.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 购物车操作类型
 *
 * @author Jason Feng
 * @since 2026-11-29 20:10
 */
@Getter
@AllArgsConstructor
public enum CartOperateTypeEnum {

    // 新增 / 更新某个 SKU 的数量（落库时为覆盖写，不累加）
    UPSERT(1),
    // 删除某个 SKU
    DELETE(2),
    // 清空购物车
    CLEAR(3),
    ;

    private final Integer code;
}
