package com.redshop.inventory.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * inventory 表实体类
 *
 * @author Jason Feng
 * @since 2026-12-01 22:39
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryDO {

    private Long id;

    private Long skuId;

    private Integer totalStock;

    private Integer availableStock;

    private Integer lockedStock;

    private Integer soldStock;

    private Integer lockVersion;

    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}