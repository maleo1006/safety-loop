package com.anxun.safetyloop.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 把 Long 序列化成字符串。
 *
 * 为什么必须这么做：主键是雪花 ID，19 位，超过了 JS 的 Number.MAX_SAFE_INTEGER（9007199254740991）。
 * 前端 JSON.parse 之后末几位会被抹成 0，再传回后端就成了另一个 ID ——
 * 典型症状是"列表能显示，点详情 404"。
 *
 * 为什么只注册 Long.class、不注册 Long.TYPE（原始类型 long）：
 * 实测（Jackson 2.15.4）：注册 Long.class 只影响包装类型，原始 long 仍然是数字。
 * 这样 VO 里的 Long id 变成 "4001..."，而分页的 long total 仍是 36，与接口契约一致。
 * 如果不小心把 Long.TYPE 也注册上，所有 long 都变字符串，前端算分页就会炸。
 *
 * 注意 Integer 不受影响：status、level、code 这些仍是数字，前端可以做 == 比较。
 */
@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer longToStringCustomizer() {
        return builder -> builder.serializerByType(Long.class, ToStringSerializer.instance);
    }
}
