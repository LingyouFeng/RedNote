package com.redshop.product.biz.consumer;

import com.alibaba.fastjson.JSON;
import com.redshop.product.biz.constant.MQConstants;
import com.redshop.product.biz.model.dto.UpdateProductCategoryMqDTO;
import com.redshop.product.biz.service.ProductService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 更新商品分类本地缓存（广播消费）
 * <p>
 * 广播模式下每个实例都会收到消息，各自刷新自己的 L1；
 * 具体数据从 Redis 重新加载，不信任消息体内容。
 *
 * @author Jason Feng
 * @since 2026-11-28 22:10
 */
@Slf4j
@Component
@RocketMQMessageListener(
        consumerGroup = "redshop_group_" + MQConstants.TOPIC_UPDATE_PRODUCT_CATEGORY_LOCAL_CACHE,   // Group
        topic = MQConstants.TOPIC_UPDATE_PRODUCT_CATEGORY_LOCAL_CACHE,   // 消费的主题 Topic
        messageModel = MessageModel.BROADCASTING    // 广播模式：每个实例都消费
)
public class UpdateCategoryLocalCacheConsumer implements RocketMQListener<String> {

    @Resource
    private ProductService productService;

    @Override
    public void onMessage(String payload) {
        log.info("## 收到更新本地商品分类消息, payload: {}", payload);
        UpdateProductCategoryMqDTO dto = JSON.parseObject(payload, UpdateProductCategoryMqDTO.class);
        log.info("## 商品分类变更, id={}, name={}, 开始刷新本实例 L1", dto.getId(), dto.getName());
        productService.refreshLocalCacheFromRedis();
    }
}
