package com.anyfork.gateway.filter.factory;

import com.anyfork.common.core.record.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.common.core.utils.CidrBlockMatcher;
import com.anyfork.common.core.utils.ip.IpUtils;
import com.anyfork.gateway.constant.FilterOrder;
import com.anyfork.gateway.constant.GatewayAttributes;
import com.anyfork.gateway.enums.RouteWhiteMode;
import com.anyfork.gateway.utils.ServerHttpResponseWriter;
import com.anyfork.gateway.utils.UrlPathResolver;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.OrderedGatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.pattern.PathPattern;

/**
 * 自定义路由白名单工厂，支持IP,URL,UID
 */
@Slf4j
@Component
public class RouteWhiteFilterFactory extends AbstractGatewayFilterFactory<RouteWhiteFilterFactory.Config> {


    public RouteWhiteFilterFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("enabled", "mode", "whiteList");
    }

    @Override
    public @NullMarked String name() {
        return "RouteWhiteList";
    }

    @Override
    public @NullMarked GatewayFilter apply(Config config) {
        // 未启用白名单，直接放行，不要求 mode/list 存在
        if (!config.isEnabled()) {
            return (exchange, chain) -> chain.filter(exchange);
        }
        // 启动/路由刷新时预解析，避免每次请求解析
        RouteWhiteMode mode = config.getMode();
        if (mode == null) {
            log.error("RouteWhite 启用时必须指定 mode: IP/URL/UID");
            return (exchange, chain) -> chain.filter(exchange);
        }
        List<String> list = config.getWhiteList();
        if (list == null || list.isEmpty()) {
            log.error("RouteWhite mode={} whiteList 为空，白名单不生效", mode);
            return (exchange, chain) -> chain.filter(exchange);
        }
        List<String> effective = list.stream().filter(StringUtils::hasText).toList();
        if (effective.isEmpty()) {
            log.error("RouteWhite mode={} whiteList 有效条目为空，白名单不生效", mode);
            return (exchange, chain) -> chain.filter(exchange);
        }
        CidrBlockMatcher matcher = mode == RouteWhiteMode.IP ? new CidrBlockMatcher(effective) : null;
        if (mode == RouteWhiteMode.IP && matcher.isEmpty()) {
            log.error("RouteWhite IP 模式无有效 CIDR 规则，白名单不生效");
            return (exchange, chain) -> chain.filter(exchange);
        }
        List<PathPattern> patterns = mode == RouteWhiteMode.URL ? UrlPathResolver.resolve(effective) : null;
        if (mode == RouteWhiteMode.URL && patterns.isEmpty()) {
            log.error("RouteWhite mode={} whiteList 有效条目为空，白名单不生效", mode);
            return (exchange, chain) -> chain.filter(exchange);
        }
        Set<String> uidSet = mode == RouteWhiteMode.UID ? Set.copyOf(effective) : Collections.emptySet();
        if (mode == RouteWhiteMode.UID && uidSet.isEmpty()) {
            log.error("RouteWhite mode={} whiteList 有效条目为空，白名单不生效", mode);
            return (exchange, chain) -> chain.filter(exchange);
        }
        return new OrderedGatewayFilter((exchange, chain) -> {
            boolean pass = switch (mode) {
                case IP -> matcher.matches(IpUtils.getClientIp(exchange.getRequest()));
                case URL -> {
                    PathContainer container = PathContainer.parsePath(exchange.getRequest().getPath().value());
                    yield patterns.stream().anyMatch(s -> s.matches(container));
                }
                case UID -> {
                    String uid = exchange.getAttribute(GatewayAttributes.UID);
                    yield StringUtils.hasText(uid) && uidSet.contains(uid);
                }
            };
            if (!pass) {
                String ip = exchange.getAttribute(GatewayAttributes.IP);
                String tradeId = exchange.getAttribute(GatewayAttributes.TRACE_ID);
                log.warn("路由白名单拦截,traceId={},ip={},url={},type={}", tradeId, ip, exchange.getRequest().getPath().value(), mode);
                JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "请求" + mode + "不在白名单，拒绝访问");
                return ServerHttpResponseWriter.webFluxRespWriter(exchange, MediaType.APPLICATION_JSON, HttpStatus.OK, err);
            }
            return chain.filter(exchange);
        }, FilterOrder.ROUTE_WHITE_ORDER);
    }

    @Getter
    @Setter
    public static class Config {

        /**
         * 白名单开关
         */
        private boolean enabled = false;

        /**
         * 白名单
         */
        private List<String> whiteList;

        /**
         * 白名单类型 IP、URL、UID
         */
        private RouteWhiteMode mode;
    }
}
