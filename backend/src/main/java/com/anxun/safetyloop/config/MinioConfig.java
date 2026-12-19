package com.anxun.safetyloop.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 客户端。配置项在 application-dev.yml 的 minio 段：
 *   endpoint / access-key-id / access-key-secret / bucket-name
 * 注意 yml 里的 key 名是 access-key-id（不是 access-key），这里按 yml 来，别两边对不上。
 *
 * 只在这里建客户端 Bean；桶名由 FileServiceImpl 自己用 @Value 读，
 * 不在这里额外注册 String Bean —— 容器里多一个 String 类型的 Bean，
 * 以后任何 @Autowired String 的地方都会因为"候选不唯一"启动失败。
 */
@Configuration
public class MinioConfig {

    @Value("${minio.endpoint}")
    private String endpoint;

    @Value("${minio.access-key-id}")
    private String accessKey;

    @Value("${minio.access-key-secret}")
    private String secretKey;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
