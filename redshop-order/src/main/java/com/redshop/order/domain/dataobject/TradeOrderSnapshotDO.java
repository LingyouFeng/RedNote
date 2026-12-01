package com.redshop.order.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


/**
 * trade_order 表实体类
 *
 * @author Jason Feng
 * @since 2026-11-30 21:31
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderSnapshotDO {

    private Long id;

    private String snapshotIdentifier;

    private Long buyerId;

    private Long sellerId;

    private Long orderId;

    private Integer snapshotType;

    private Integer snapshotVersion;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private String snapshotJson;
}