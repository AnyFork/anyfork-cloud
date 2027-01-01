package com.anyfork.gateway.filter;

import com.alibaba.fastjson2.JSON;
import com.anyfork.gateway.constant.FilterOrder;
import com.anyfork.gateway.utils.UrlPathResolver;
import java.util.List;
import java.util.Map;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关层拦截/v3/api-doc请求，修改响应结果中servers字段值为网关域名，避免暴露子业务ip信息
 */
@Component
public class OpenApiModifyFilter implements  GlobalFilter,Ordered {

    private final ModifyResponseBodyGatewayFilterFactory factory;

    public OpenApiModifyFilter(ModifyResponseBodyGatewayFilterFactory factory) {
        this.factory = factory;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path=exchange.getRequest().getURI().getPath();
        if(!path.endsWith("/v3/api-doc")){
            return chain.filter(exchange);
        }
        ModifyResponseBodyGatewayFilterFactory.Config config = new ModifyResponseBodyGatewayFilterFactory.Config();
        config.setRewriteFunction(byte[].class, byte[].class, (ex, body) -> {
            Map<String, Object> openApi = JSON.parseObject(body,Map.class);
            String prefix = path.substring(0, path.indexOf("/v3/api-docs"));
            String gatewayBase = UrlPathResolver.resolveGatewayBase(ex) + prefix;
            openApi.put("servers", List.of(Map.of("url", gatewayBase, "description", "网关统一入口")));
            return Mono.just(JSON.toJSONBytes(openApi));
        });
        return factory.apply(config).filter(exchange, chain);
    }

    @Override
    public int getOrder() {
        return FilterOrder.OPEN_API_MODIFY_ORDER;
    }
}
