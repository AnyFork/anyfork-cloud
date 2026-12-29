package com.anyfork.gateway.config;

import com.anyfork.gateway.handler.GatewayExceptionHandler;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
/**
 * 配置网关全局异常处理器
 */
@Configuration(proxyBeanMethods = false)
public class GatewayExceptionConfig {

    @Bean
    @Order(-2)
    public ErrorWebExceptionHandler errorWebExceptionHandler() {
        return new GatewayExceptionHandler();
    }
    
}
