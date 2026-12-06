package com.redshop.order.enums;

import com.rednote.common.exception.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单模块错误码
 *
 * @author Jason Feng
 * @since 2026-12-02 16:55
 */
@Getter
@AllArgsConstructor
public enum OrderResultCodeEnum implements BaseExceptionInterface {

    // ----------- 业务异常状态码 -----------
    NOT_LOGIN(23001, "用户未登录"),
    ITEM_EMPTY(23002, "下单商品不能为空"),
    SKU_NOT_FOUND(23003, "商品不存在或已下架"),
    INVENTORY_NOT_ENOUGH(23004, "商品库存不足"),
    ORDER_NOT_EXIST(23005, "订单不存在"),
    ORDER_STATUS_ILLEGAL(23006, "当前订单状态不支持该操作"),
    ORDER_NOT_BELONG_TO_USER(23007, "无权操作该订单"),
    SUBMIT_FAIL(23008, "下单失败，请稍后重试"),
    SUBMIT_DUPLICATE(23009, "请勿重复提交"),
    ORDER_EXPIRED(23010, "订单已超时，无法支付"),
    ID_GENERATE_FAIL(23011, "订单号生成失败，请稍后重试"),
    INVENTORY_ROLLBACK_FAIL(23012, "库存回滚失败"),
    CHECKOUT_EXPIRED(23013, "页面已过期，请刷新"),
    ;

    private final Integer code;
    private final String message;
}
