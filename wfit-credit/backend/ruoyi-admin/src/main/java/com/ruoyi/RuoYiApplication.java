package com.ruoyi;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 若依后端启动入口（整合 ruoyi-system / ruoyi-framework / ruoyi-credit）
 */
@SpringBootApplication(scanBasePackages = "com.ruoyi")
@MapperScan({"com.ruoyi.system.mapper", "com.ruoyi.credit.mapper"})
public class RuoYiApplication {

    public static void main(String[] args) {
        SpringApplication.run(RuoYiApplication.class, args);
    }
}
