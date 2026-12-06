package com.redshop.order.rpc;

import com.rednote.common.exception.BusinessException;
import com.rednote.leaf.api.feign.LeafFeignApi;
import com.redshop.order.enums.OrderResultCodeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 分布式 ID 服务（Leaf 雪花模式）
 * <p>
 * 订单号统一走同一个 snowflake 业务标识，保证全局唯一；
 * 雪花模式依赖 Leaf 的 ZooKeeper（leaf.snowflake.zk.address），不做号段预分配。
 *
 * @author Jason Feng
 * @since 2026-12-02 17:00
 */
@Slf4j
@Component
public class LeafRpcService {

    /**
     * Leaf 雪花模式业务标识
     */
    private static final String SNOWFLAKE_KEY = "redshop-order";

    @Resource
    private LeafFeignApi leafFeignApi;

    /**
     * 生成父单号（一次下单）
     *
     * @return 形如 T1970000000000000001
     */
    public String generateTradeNo() {
        return "T" + getSnowflakeId();
    }

    /**
     * 生成子订单号（按店铺拆单后每单一个）
     *
     * @return 子订单号
     */
    public Long generateOrderId() {
        String snowflakeId = getSnowflakeId();
        try {
            return Long.valueOf(snowflakeId);
        } catch (NumberFormatException e) {
            log.error("==> Leaf 返回的雪花 ID 不是数字, id: {}", snowflakeId, e);
            throw new BusinessException(OrderResultCodeEnum.ID_GENERATE_FAIL);
        }
    }

    private String getSnowflakeId() {
        String snowflakeId;
        try {
            snowflakeId = leafFeignApi.getSnowflakeId(SNOWFLAKE_KEY);
        } catch (Exception e) {
            log.error("==> 调用 Leaf 雪花模式生成 ID 异常, key: {}", SNOWFLAKE_KEY, e);
            throw new BusinessException(OrderResultCodeEnum.ID_GENERATE_FAIL);
        }
        if (StringUtils.isBlank(snowflakeId)) {
            log.error("==> Leaf 返回的雪花 ID 为空, key: {}", SNOWFLAKE_KEY);
            throw new BusinessException(OrderResultCodeEnum.ID_GENERATE_FAIL);
        }
        return snowflakeId;
    }
}
