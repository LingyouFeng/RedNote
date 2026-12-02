package com.redshop.inventory.biz;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 商品库存启动类
 *
 * @author Jason Feng
 * @since 2026-12-01 19:57
 */
@Slf4j
@SpringBootApplication
@EnableFeignClients(basePackages = "com.redshop")
public class RedShopInventoryBizApp {

    public static void main(String[] args) {
        log.info("RedShop-Inventory-Biz开始启动！");
        SpringApplication.run(RedShopInventoryBizApp.class, args);
        log.info("RedShop-Inventory-Biz启动完成！");
    }

}
