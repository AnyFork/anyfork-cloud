package com.anyfork.gateway.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

@Slf4j
public class UrlPathResolver {

    private static final PathPatternParser PARSER = new PathPatternParser();

    /**
     * 解析url
     * @param urls
     * @return
     */
    public static List<PathPattern> resolve(List<String> urls) {
        if (ObjectUtils.isEmpty(urls)) {
            return Collections.emptyList();
        }
        List<PathPattern> newPatterns = new ArrayList<>(urls.size());
        if (ObjectUtils.isNotEmpty(urls)) {
            newPatterns = new ArrayList<>(urls.size());
            for (String url : urls) {
                try {
                    newPatterns.add(PARSER.parse(url));
                } catch (Exception e) {
                    log.warn("非法URL模式，已跳过: {}", url, e);
                }
            }
        }
        return newPatterns;
    }

    /**
     * 解析网关请求scheme+域名
     * @param exchange
     * @return String
     */
    public static String resolveGatewayBase(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        HttpHeaders headers = request.getHeaders();
        // 1. 协议：优先 X-Forwarded-Proto，其次看当前请求是否 HTTPS
        String scheme = headers.getFirst("X-Forwarded-Proto");
        if (scheme == null || scheme.isBlank()) {
            scheme = request.getURI().getScheme();
        }
        // 2. Host：优先 X-Forwarded-Host，其次 Host 头，最后 URI
        String host = headers.getFirst("X-Forwarded-Host");
        if (host == null || host.isBlank()) {
            host = headers.getFirst(HttpHeaders.HOST);
        }
        if (host == null || host.isBlank()) {
            host = request.getURI().getHost() + ":" + request.getURI().getPort();
        }
        // 3. 端口：如果 X-Forwarded-Port 存在且 Host 里没带端口，拼上
        String port = headers.getFirst("X-Forwarded-Port");
        if (port != null && !port.isBlank() && !host.contains(":")) {
            host = host + ":" + port;
        }
        return scheme + "://" + host;
    }
    
}
