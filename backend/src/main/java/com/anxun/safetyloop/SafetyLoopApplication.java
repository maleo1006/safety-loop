package com.anxun.safetyloop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 安巡 SafetyLoop 启动类
 */
@SpringBootApplication
@MapperScan("com.anxun.safetyloop.mapper")
public class SafetyLoopApplication {

    public static void main(String[] args) {
        SpringApplication.run(SafetyLoopApplication.class, args);
    }
}
