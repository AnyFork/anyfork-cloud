package com.anyfork.gateway.filter;

import com.anyfork.common.core.record.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.gateway.config.properties.GlobalUidBlackProperties;
import com.anyfork.gateway.constant.FilterOrder;
import com.anyfork.gateway.constant.GatewayAttributes;
import com.anyfork.gateway.utils.ServerHttpResponseWriter;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class UidBlackListFilter implements GlobalFilter, Ordered {

    private final GlobalUidBlackProperties globalUidBlackProperties;

    public UidBlackListFilter(GlobalUidBlackProperties globalUidBlackProperties) {
        this.globalUidBlackProperties = globalUidBlackProperties;
    }

    @Override
    public @NullMarked Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String uid = exchange.getAttribute(GatewayAttributes.UID);
        if (globalUidBlackProperties.isEnabled() && uid != null && globalUidBlackProperties.getBlackList().contains(uid)) {
            String ip = exchange.getAttribute(GatewayAttributes.IP);
            String tradeId = exchange.getAttribute(GatewayAttributes.TRACE_ID);
            log.warn("全局UID黑名单拦截 traceId={},ip={},uid={},url={}", tradeId, ip, uid, exchange.getRequest().getPath().value());
            JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "请求UID在黑名单，拒绝访问!");
            return ServerHttpResponseWriter.webFluxRespWriter(exchange, MediaType.APPLICATION_JSON, HttpStatus.OK, err);
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return FilterOrder.UID_BLACK_ORDER;
    }

}
