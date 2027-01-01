package com.anyfork.gateway.filter;

import com.anyfork.common.core.utils.ip.IpUtils;
import com.anyfork.gateway.constant.FilterOrder;
import com.anyfork.gateway.constant.GatewayAttributes;
import com.anyfork.gateway.constant.ServerHttpHeader;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关访问日志过滤器：包裹整条过滤器链，记录请求元信息、状态码、耗时、拦截原因
 */
@Component
public class AccessLogsFilter implements GlobalFilter, Ordered {

    private static final Logger ACCESS_LOG = LoggerFactory.getLogger("GATEWAY_ACCESS");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = System.currentTimeMillis();
        // traceId：优先透传上游，没有就生成
        String traceId = exchange.getRequest().getHeaders().getFirst(ServerHttpHeader.TRACE_ID);
        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }
        final String finalTraceId = traceId;
        final String clientIp = IpUtils.getClientIp(exchange.getRequest());
        final String method = exchange.getRequest().getMethod().name();
        final String path = exchange.getRequest().getPath().value();
        // 透传其他过滤器
        exchange.getAttributes().put(GatewayAttributes.TRACE_ID, traceId);
        // 透传IP，避免重复获取
        exchange.getAttributes().put(GatewayAttributes.IP, clientIp);
        // 将 traceId 透传给下游，便于业务日志串联
        ServerHttpRequest mutated = exchange.getRequest().mutate().header(ServerHttpHeader.TRACE_ID, finalTraceId).build();
        // 将traceId添加到响应头，并在响应头暴露字段，便于获取
        exchange.getResponse().getHeaders().set(ServerHttpHeader.TRACE_ID, finalTraceId);
        exchange.getResponse().getHeaders().set(ServerHttpHeader.ACEH, ServerHttpHeader.TRACE_ID);
        return chain.filter(exchange.mutate().request(mutated).build())
            .doFinally(signal -> {
                long cost = System.currentTimeMillis() - start;
                Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
                String routeId = route != null ? route.getId() : "-";
                HttpStatusCode status = exchange.getResponse().getStatusCode();
                int statusCode = status != null ? status.value() : -1;
                Object uid = exchange.getAttribute(GatewayAttributes.UID);
                Object blockReason = exchange.getAttribute(GatewayAttributes.BLOCK_REASON);
                String reason = blockReason != null ? blockReason.toString() : "-";
                // 结构化日志，便于 Filebeat/ES 解析；也可改为 JSON 输出
//                ACCESS_LOG.info("[gateway_access] traceId={}，ip={}，uid={}，method={}，path={}，route={}，status={}，costMs={}，reason={}，signal={}",
//                         finalTraceId, clientIp, uid != null ? uid : "-", method, path, routeId, statusCode, cost, reason, signal.name());
                ACCESS_LOG.info("{\"traceId\":\"{}\",\"ip\":\"{}\",\"uid\":\"{}\",\"method\":\"{}\",\"path\":\"{}\",\"route\":\"{}\",\"status\":{},\"costMs\":{},\"reason\":\"{}\",\"signal\":\"{}\"}",
                                finalTraceId, clientIp, uid != null ? uid : "-", method, path, routeId,
                                statusCode, cost, reason, signal.name());
            });
    }

    @Override
    public int getOrder() {
        return FilterOrder.ACCESS_LOGS_ORDER;
    }
}
