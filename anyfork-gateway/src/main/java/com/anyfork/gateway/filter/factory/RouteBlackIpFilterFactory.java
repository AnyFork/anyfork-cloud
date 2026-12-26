package com.anyfork.gateway.filter.factory;

import com.anyfork.common.core.domain.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.common.core.utils.ServletUtils;
import com.anyfork.common.core.utils.UltraFastZeroAllocMatcher;
import com.anyfork.common.core.utils.ip.IpUtils;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 自定义IP黑名单拦截器工厂，路由级别访问规则：黑名单内IP拦截访问，支持精准IP和IP网段
 */
@Slf4j
@Component
public class RouteBlackIpFilterFactory extends AbstractGatewayFilterFactory<RouteBlackIpFilterFactory.Config> {

    public RouteBlackIpFilterFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("enabled", "ipList");
    }

    @Override
    public @NullMarked String name() {
        return "RouteBlackIp";
    }

    @Override
    public @NullMarked GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            // 黑名单开关未开或者黑名单为空，跳过
            if (Boolean.FALSE.equals(config.getEnabled()) || Objects.isNull(config.getIpList()) || config.getIpList().isEmpty()) {
                return chain.filter(exchange);
            }
            String ip = IpUtils.getClientIp(exchange.getRequest());
            boolean match = config.getMatcher().isBlocked(ip);
            //  黑名单限制访问
            if (match) {
                log.warn("IP {} 命中路由黑名单拦截", ip);
                JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "IP在路由黑名单，拒绝访问");
                return ServletUtils.webFluxRespWriter(exchange.getResponse(), MediaType.APPLICATION_JSON, HttpStatus.OK, err);
            }
            return chain.filter(exchange);
        };
    }

    @Getter
    @Setter
    public static class Config {

        /**
         * 黑名单开关
         */
        private Boolean enabled = false;

        /**
         * 黑名单开关
         */
        private List<String> ipList;

        /**
         * 黑名单匹配器
         */
        private volatile UltraFastZeroAllocMatcher matcher;

        public void setIpList(List<String> ipList) {
            this.ipList = ipList;
            this.matcher = null;
        }

        public UltraFastZeroAllocMatcher getMatcher() {
            if (matcher == null) {
                synchronized (this) {
                    if (matcher == null) {
                        List<String> safe = Objects.nonNull(ipList) ? ipList : Collections.emptyList();
                        matcher = new UltraFastZeroAllocMatcher(safe);
                        log.debug("路由黑名单初始化关闭，matcher信息：{}", matcher.getInitInfo());
                    }
                }
            }
            return matcher;
        }
    }
}
