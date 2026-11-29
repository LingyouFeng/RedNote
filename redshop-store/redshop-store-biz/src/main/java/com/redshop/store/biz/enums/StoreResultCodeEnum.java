package com.redshop.store.biz.enums;

import com.rednote.common.exception.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商家店铺模块错误码枚举类
 *
 * @author Jason Feng
 * @since 2026-11-29 17:47
 */
@Getter
@AllArgsConstructor
public enum StoreResultCodeEnum implements BaseExceptionInterface {

    // ----------- 业务异常状态码 -----------
    STORE_NOT_EXIST(21001, "商家店铺不存在"),
    STORE_DISABLED(21002, "商家店铺已停业"),
    ;

    private final Integer code;
    private final String message;
}
