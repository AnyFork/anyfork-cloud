package com.anyfork.gateway.filter.factory;

import com.anyfork.common.core.domain.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.common.core.utils.ServletUtils;
import com.anyfork.common.core.utils.UltraFastZeroAllocMatcher;
import com.anyfork.common.core.utils.ip.IpUtils;
import com.anyfork.gateway.enums.IpControlMode;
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
 * 自定义IP白名单拦截器工厂，路由级别访问规则：ACCESS白名单准入，PASS白名单豁免放行，支持精准IP和IP网段
 */
@Slf4j
@Component
public class RouteWhiteIpFilterFactory extends AbstractGatewayFilterFactory<RouteWhiteIpFilterFactory.Config> {

    public RouteWhiteIpFilterFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("enabled", "mode", "ipList");
    }

    @Override
    public @NullMarked String name() {
        return "RouteWhiteIp";
    }

    @Override
    public @NullMarked GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            // 白名单功能未开启或者白名单为空，跳过
            if (Boolean.FALSE.equals(config.getEnabled()) || Objects.isNull(config.getIpList()) || config.getIpList().isEmpty()) {
                return chain.filter(exchange);
            }
            String ip = IpUtils.getClientIp(exchange.getRequest());
            boolean match = config.getMatcher().isBlocked(ip);
            IpControlMode mode = config.getMode();
            if (IpControlMode.ACCESS == mode) {
                // 非白名单IP禁止访问
                if (!match) {
                    log.warn("IP: {}未命中白名单准入策略，拒绝", ip);
                    JsonResult<Void> err = JsonResult.error(ResponseEnum.ACCESS_DENIED, "IP不在白名单准入列表，拒绝访问!");
                    return ServletUtils.webFluxRespWriter(exchange.getResponse(), MediaType.APPLICATION_JSON, HttpStatus.OK, err);
                }
            } else if (IpControlMode.PASS == mode) {
                // 白名单IP豁免放行
                if (match) {
                    log.debug("IP: {}白名单豁免放行", ip);
                    return chain.filter(exchange);
                }
            }
            return chain.filter(exchange);
        };
    }

    @Getter
    @Setter
    public static class Config {

        /**
         * 路由白名单开关
         */
        private Boolean enabled = false;

        /**
         * 路由白名单模式: ACCESS 准入其他拦截 PASS 豁免放行
         */
        private IpControlMode mode;

        /**
         * 路由白名单
         */
        private List<String> ipList;

        /**
         * 白名单匹配器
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
                        log.debug("路由白名单初始化关闭，matcher信息：{}", matcher.getInitInfo());
                    }
                }
            }
            return matcher;
        }
    }
}
