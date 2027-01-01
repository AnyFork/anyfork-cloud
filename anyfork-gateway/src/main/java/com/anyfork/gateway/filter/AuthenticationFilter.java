package com.anyfork.gateway.filter;

import com.anyfork.gateway.config.properties.GlobalUrlWhiteProperties;
import com.anyfork.gateway.constant.FilterOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class AuthenticationFilter implements GlobalFilter, Ordered {

    private final GlobalUrlWhiteProperties globalUrlWhiteProperties;

    public AuthenticationFilter(GlobalUrlWhiteProperties globalUrlWhiteProperties) {
        this.globalUrlWhiteProperties = globalUrlWhiteProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (globalUrlWhiteProperties.isEnabled()) {
            PathContainer container = PathContainer.parsePath(exchange.getRequest().getPath().value());
            boolean match = globalUrlWhiteProperties.getPatterns().stream().anyMatch(s -> s.matches(container));
            if (match) {
                return chain.filter(exchange);
            }
        }
        // 认证逻辑暂留
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return FilterOrder.AUTH_ORDER;
    }

}
