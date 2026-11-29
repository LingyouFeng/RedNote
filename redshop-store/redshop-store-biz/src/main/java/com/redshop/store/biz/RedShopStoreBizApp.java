package com.redshop.store.biz;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;


/**
 * 商家店铺服务启动类
 *
 * @author Jason Feng
 * @since 2026-11-29 17:07
 */
@Slf4j
@SpringBootApplication
@EnableFeignClients(basePackages = "com.redshop")
public class RedShopStoreBizApp {

    public static void main(String[] args) {
        log.info("RedShop-Store-Biz开始启动！");
        SpringApplication.run(RedShopStoreBizApp.class, args);
        log.info("RedShop-Store-Biz启动完成！");
    }

}
