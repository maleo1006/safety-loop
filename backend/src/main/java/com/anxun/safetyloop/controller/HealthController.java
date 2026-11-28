package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 健康检查：部署后用于探活，也是 W7 监控的最小抓手。
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.ok(Map.of(
                "status", "UP",
                "time", LocalDateTime.now().toString(),
                "app", "safety-loop"
        ));
    }
}
