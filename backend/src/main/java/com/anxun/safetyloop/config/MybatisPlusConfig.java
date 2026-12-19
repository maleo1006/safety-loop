package com.anxun.safetyloop.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 插件配置。
 *
 * 两个插件缺一不可：
 *   1) 分页：不配的话 Page 查询会返回全量数据 —— 线上最经典的"越查越慢"。
 *   2) 乐观锁：不配的话 @Version 完全不生效，updateById 不会带 version 条件，
 *      并发派发/复查时两个人会同时成功，最后一条覆盖前一条，数据对不上还查不出原因。
 *
 * 顺序：分页在前、乐观锁在后，按官方推荐。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L);   // 单页最多 100 条，防止前端传 pageSize=9999
        interceptor.addInnerInterceptor(pagination);

        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }
}
