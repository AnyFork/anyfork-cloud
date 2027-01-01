package com.anyfork.gateway.filter;

import com.anyfork.common.core.record.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.gateway.config.properties.GlobalIpBlackProperties;
import com.anyfork.gateway.constant.FilterOrder;
import com.anyfork.gateway.constant.GatewayAttributes;
import com.anyfork.gateway.utils.ServerHttpResponseWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import org.springframework.http.MediaType;

@Component
@Slf4j
@RequiredArgsConstructor
public class IpBlackListFilter implements GlobalFilter, Ordered {

    private final GlobalIpBlackProperties globalBlackIpProperties;

    @Override
    public @NullMarked Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!globalBlackIpProperties.isEnabled()) {
            return chain.filter(exchange);
        }
        String ip = exchange.getAttribute(GatewayAttributes.IP);
        boolean match = globalBlackIpProperties.getMatcher().matches(ip);
        if (match) {
            String tradeId = exchange.getAttribute(GatewayAttributes.TRACE_ID);
            log.warn("全局IP黑名单拦截 traceId={},ip={},url={}", tradeId, ip, exchange.getRequest().getPath().value());
            JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "请求IP在黑名单，拒绝访问!");
            return ServerHttpResponseWriter.webFluxRespWriter(exchange, MediaType.APPLICATION_JSON, HttpStatus.OK, err);
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return FilterOrder.IP_BLACK_ORDER;
    }
}
