package com.redshop.product.biz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商品状态
 *
 * @author Jason Feng
 * @since 2026-11-29 15:42
 */
@Getter
@AllArgsConstructor
public enum ProductStatusEnum {

    // 草稿
    DRAFT(0),
    // 待上架
    WAIT_ON_SALE(1),
    // 已上架
    ON_SALE(2),
    // 已下架
    OFF_SALE(3),
    // 已售罄
    SOLD_OUT(4),
    ;

    private final Integer code;

}
