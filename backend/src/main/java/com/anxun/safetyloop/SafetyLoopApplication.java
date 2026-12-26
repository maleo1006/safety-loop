package com.anxun.safetyloop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SafetyLoop 启动类
 */
@EnableScheduling
@SpringBootApplication
@MapperScan(basePackages = {
        "com.anxun.safetyloop.mapper",
        "com.anxun.safetyloop.messaging.outbox",
        "com.anxun.safetyloop.notification"
})
public class SafetyLoopApplication {

    public static void main(String[] args) {
        SpringApplication.run(SafetyLoopApplication.class, args);
    }
}