package com.anyfork.gateway.filter;

import com.anyfork.common.core.record.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.gateway.config.properties.GlobalUrlBlackProperties;
import com.anyfork.gateway.constant.FilterOrder;
import com.anyfork.gateway.constant.GatewayAttributes;
import com.anyfork.gateway.utils.ServerHttpResponseWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 全局url黑名单过滤器
 */
@Component
@Slf4j
public class UrlBlackListFilter implements GlobalFilter, Ordered {

    private final GlobalUrlBlackProperties globalUrlBlackProperties;

    public UrlBlackListFilter(GlobalUrlBlackProperties globalUrlBlackProperties) {
        this.globalUrlBlackProperties = globalUrlBlackProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (globalUrlBlackProperties.isEnabled()) {
            PathContainer container = PathContainer.parsePath(exchange.getRequest().getPath().value());
            boolean match = globalUrlBlackProperties.getPatterns().stream().anyMatch(s -> s.matches(container));
            if (match) {
                String ip = exchange.getAttribute(GatewayAttributes.IP);
                String tradeId = exchange.getAttribute(GatewayAttributes.TRACE_ID);
                log.warn("全局URL黑名单拦截 traceId={},ip={},url:{}", tradeId, ip, container.value());
                JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "请求URL在黑名单，拒绝访问!");
                return ServerHttpResponseWriter.webFluxRespWriter(exchange, MediaType.APPLICATION_JSON, HttpStatus.OK, err);
            }
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return FilterOrder.URL_BLACK_ORDER;
    }

}
