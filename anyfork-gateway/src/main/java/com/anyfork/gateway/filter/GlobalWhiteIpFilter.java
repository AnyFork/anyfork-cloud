package com.anyfork.gateway.filter;

import com.anyfork.common.core.domain.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.common.core.utils.ServletUtils;
import com.anyfork.common.core.utils.ip.IpUtils;
import com.anyfork.gateway.config.properties.GlobalWhiteIpProperties;
import com.anyfork.gateway.enums.IpControlMode;
import org.springframework.http.MediaType;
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

@Component
@RequiredArgsConstructor
@Slf4j
public class GlobalWhiteIpFilter implements GlobalFilter, Ordered {

    private final GlobalWhiteIpProperties globalWhiteIpProperties;

    @Override
    public @NullMarked Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 全局白名单未开或者白名单为空，跳过
        if (Boolean.FALSE.equals(globalWhiteIpProperties.getEnabled()) || Objects.isNull(globalWhiteIpProperties.getIpList()) || globalWhiteIpProperties.getIpList().isEmpty()) {
            return chain.filter(exchange);
        }
        String ip = IpUtils.getClientIp(exchange.getRequest());
        boolean match = globalWhiteIpProperties.getMatcher().isBlocked(ip);
        if (IpControlMode.ACCESS == globalWhiteIpProperties.getMode()) {
            // 非白名单拒绝访问
            if (!match) {
                log.warn("全局白名单准入拒绝 IP:{}", ip);
                JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "IP不在全局白名单准入列表，拒绝访问!");
                return ServletUtils.webFluxRespWriter(exchange.getResponse(), MediaType.APPLICATION_JSON, HttpStatus.OK, err);
            }
        } else if (IpControlMode.PASS == globalWhiteIpProperties.getMode()) {
            // 白名单豁免放行
            if (match) {
                log.debug("全局白名单豁免 IP:{}", ip);
                return chain.filter(exchange);
            }
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE;
    }

}
