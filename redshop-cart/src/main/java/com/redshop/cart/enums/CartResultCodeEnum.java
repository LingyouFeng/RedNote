package com.redshop.cart.enums;

import com.rednote.common.exception.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 购物车模块错误码枚举类
 *
 * @author Jason Feng
 * @since 2026-11-29 18:28
 */
@Getter
@AllArgsConstructor
public enum CartResultCodeEnum implements BaseExceptionInterface {

    // ----------- 业务异常状态码 -----------
    NOT_LOGIN(22001, "用户未登录"),
    SKU_NOT_EXIST(22002, "商品不存在或已删除"),
    SKU_OFF_SALE(22003, "商品已下架，无法加入购物车"),
    QUANTITY_INVALID(22004, "购买数量不合法"),
    CART_ITEM_NOT_EXIST(22005, "购物车中不存在该商品"),
    CART_OPERATE_ERROR(22006, "购物车操作失败，请稍后重试"),
    SKU_NOT_SAME_SPU(22007, "只能切换同一个商品下的规格"),
    ;

    private final Integer code;
    private final String message;
}
