package com.redshop.inventory.biz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 库存操作类型
 *
 * @author Jason Feng
 * @since 2026-12-02 16:20
 */
@Getter
@AllArgsConstructor
public enum InventoryOperateTypeEnum {

    // 下单预扣：可售 -> 占用
    PREDEDUCT(1, "下单预扣"),
    // 支付确认：占用 -> 已售
    CONFIRM(2, "支付确认"),
    // 取消回滚：占用 -> 可售
    CANCEL_ROLLBACK(3, "取消回滚"),
    // 超时回滚：占用 -> 可售
    TIMEOUT_ROLLBACK(4, "超时回滚"),
    // 退款回滚：已售 -> 可售
    REFUND_ROLLBACK(5, "退款回滚"),
    ;

    private final Integer code;
    private final String desc;

    public static InventoryOperateTypeEnum getOperateType(Integer bizType) {
        for (InventoryOperateTypeEnum typeEnum : InventoryOperateTypeEnum.values()) {
            if (typeEnum.getCode().equals(bizType)) {
                return typeEnum;
            }
        }
        return null;
    }
}
