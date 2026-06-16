package com.qzh.adx.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus配置类
 * 用于配置MyBatis-Plus的拦截器，特别是分页插件
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 配置MyBatis-Plus的拦截器
     *
     * @return MybatisPlusInterceptor 拦截器实例，包含分页插件
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        // 创建MyBatis-Plus拦截器实例
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 添加分页插件到拦截器中
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        // 返回配置好的拦截器
        return interceptor;
    }
}
