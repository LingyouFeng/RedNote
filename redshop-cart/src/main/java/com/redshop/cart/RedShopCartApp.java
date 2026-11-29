package com.redshop.cart;


import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 购物车服务启动类
 *
 * @author Jason Feng
 * @since 2026-11-29 15:28
 */
@Slf4j
@SpringBootApplication
@EnableFeignClients(basePackages = "com.redshop")
public class RedShopCartApp {

    public static void main(String[] args) {
        log.info("RedShop-Cart开始启动！");
        SpringApplication.run(RedShopCartApp.class, args);
        log.info("RedShop-Cart启动完成！");
    }

}
