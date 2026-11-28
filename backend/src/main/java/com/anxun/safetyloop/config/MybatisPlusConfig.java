package com.anxun.safetyloop.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置：分页插件。
 * 不配分页插件的话，Page 查询会返回全量数据——线上最容易埋雷的地方之一。
 *
 * TODO(W4)：写隐患派发接口时，这里必须再加一个乐观锁插件，否则 @Version 不生效、并发派发挡不住：
 *   interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
 * 现在不加是因为还没有并发写入的接口，加了也无法验证；到期不能忘。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L);   // 单页最多 100 条，防止前端传 pageSize=9999
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }
}
