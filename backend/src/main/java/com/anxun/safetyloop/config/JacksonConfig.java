package com.anxun.safetyloop.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 全局定制，两件事：
 *
 * 1) Long → String：主键是雪花 ID（19 位），超过 JS 的 Number.MAX_SAFE_INTEGER。
 *    前端 JSON.parse 之后末几位会被抹成 0，再传回后端就成了另一个 ID——
 *    典型症状是"列表能显示，点详情 404"。
 *    只注册 Long.class、不注册 Long.TYPE：包装类型变字符串，分页的 long total 仍是数字。
 *
 * 2) 时间格式 yyyy-MM-dd HH:mm:ss（docs/04 §1.5 契约）：
 *    spring.jackson.date-format 只管 java.util.Date，对 LocalDateTime 不生效（默认 ISO 带 T）。
 *    前端提交 "2026-12-25 18:00:00" 会直接 400，必须这里统一反序列化格式。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            builder.serializerByType(Long.class, ToStringSerializer.instance);

            builder.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME));
            builder.deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME));
            builder.serializerByType(LocalDate.class, new LocalDateSerializer(DATE));
            builder.deserializerByType(LocalDate.class, new LocalDateDeserializer(DATE));
        };
    }
}
