package com.redshop.order.config;

import com.redshop.order.enums.OrderEventEnum;
import com.redshop.order.enums.OrderStatusEnum;
import com.redshop.order.model.dto.OrderTransitionDTO;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.statemachine.data.redis.RedisStateMachineContextRepository;
import org.springframework.statemachine.data.redis.RedisStateMachinePersister;
import org.springframework.statemachine.persist.RepositoryStateMachinePersist;
import org.springframework.statemachine.persist.StateMachinePersister;

/**
 * 状态机持久化配置类
 *
 * @author Jason Feng
 * @since 2026-12-05 10:14
 */
@Configuration
public class StateMachinePersistConfig {

    private static final String KEY_NAMESPACE = "ssm:context:";

    @Bean(name = "orderStateMachinePersister")
    public StateMachinePersister<OrderStatusEnum, OrderEventEnum, String> orderStateMachinePersister(
            RedisConnectionFactory redisConnectionFactory) {

        // 1. 创建基于 Redis 的上下文仓库
        RedisStateMachineContextRepository<OrderStatusEnum, OrderEventEnum> repository =
                new RedisStateMachineContextRepository<>(
                        redisConnectionFactory,
                        KEY_NAMESPACE,
                        kryo -> {
                            // 注册所有自定义的状态（State）枚举
                            kryo.register(OrderStatusEnum.class);
                            // 注册所有自定义的事件（Event）枚举
                            kryo.register(OrderEventEnum.class);
                            // 注册事件 header 的自定义类型
                            kryo.register(OrderTransitionDTO.class);
                            // 如果事件 header 或 extended-state 中包含其他自定义类型，也需在此注册
                        }
                );

        // 2. 用仓库构建 StateMachinePersist
        RepositoryStateMachinePersist<OrderStatusEnum, OrderEventEnum> persist =
                new RepositoryStateMachinePersist<>(repository);

        // 3. 最终返回 RedisStateMachinePersister 实例
        return new RedisStateMachinePersister<>(persist);
    }
}
