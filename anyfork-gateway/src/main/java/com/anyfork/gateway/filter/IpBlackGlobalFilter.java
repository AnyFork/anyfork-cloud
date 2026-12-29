package com.anyfork.gateway.filter;

import com.anyfork.common.core.utils.ip.IpUtils;
import com.anyfork.common.core.domain.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.common.core.utils.ServletUtils;
import com.anyfork.gateway.config.properties.GlobalBlackIpProperties;
import java.util.Objects;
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
public class GlobalBlackIpFilter implements GlobalFilter, Ordered {

    private final GlobalBlackIpProperties globalBlackIpProperties;

    @Override
    public @NullMarked Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (Boolean.FALSE.equals(globalBlackIpProperties.getEnabled()) || Objects.isNull(globalBlackIpProperties.getIpList()) || globalBlackIpProperties.getIpList().isEmpty()) {
            return chain.filter(exchange);
        }
        String ip = IpUtils.getClientIp(exchange.getRequest());
        boolean match = globalBlackIpProperties.getMatcher().isBlocked(ip);
        // 黑名单全局拦截
        if (match) {
            log.warn("全局黑名单拦截 IP:{}", ip);
            JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "IP 在全局黑名单，拒绝访问");
            return ServletUtils.webFluxRespWriter(exchange.getResponse(), MediaType.APPLICATION_JSON, HttpStatus.OK, err);
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        // 确保全局黑名单在白名单之后执行
        return Integer.MIN_VALUE + 1;
    }
}
