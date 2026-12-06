package com.redshop.order;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;


/**
 * 订单服务启动类
 *
 * @author Jason Feng
 * @since 2026-11-30 18:01
 */
@Slf4j
@SpringBootApplication
@EnableFeignClients(basePackages = {"com.redshop", "com.rednote"})
public class RedShopOrderApp {

    public static void main(String[] args) {
        log.info("RedShop-Order开始启动！");
        SpringApplication.run(RedShopOrderApp.class, args);
        log.info("RedShop-Order启动完成！");
    }

}
