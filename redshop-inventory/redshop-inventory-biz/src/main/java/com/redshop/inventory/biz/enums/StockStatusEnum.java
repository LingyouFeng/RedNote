package com.redshop.inventory.biz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 库存余量状态
 *
 * @author Jason Feng
 * @since 2026-12-03 15:00
 */
@Getter
@AllArgsConstructor
public enum StockStatusEnum {

    // 库存充足
    SUFFICIENT(1, "充足"),
    // 库存不多，即将售罄
    ALMOST_SOLD_OUT(2, "即将售罄"),
    // 已售罄
    SOLD_OUT(3, "已售罄"),
    ;

    private final Integer code;
    private final String desc;
}
