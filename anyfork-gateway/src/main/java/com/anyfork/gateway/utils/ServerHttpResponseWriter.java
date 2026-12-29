package com.anyfork.gateway.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.anyfork.common.core.domain.JsonResult;
import com.anyfork.gateway.constant.GatewayAttributes;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 客户端工具类
 */
public class ServerHttpResponseWriter {

    /**
     * 设置webflux模型响应
     *
     * @param response    ServerHttpResponse
     * @param contentType content-type
     * @param status      http状态码
     * @param jsonResult  响应对象
     * @return Mono<Void>
     */
    public static Mono<Void> webFluxRespWriter(ServerWebExchange exchange, MediaType contentType, HttpStatus status, JsonResult<?> jsonResult) {
        ServerHttpResponse response = exchange.getResponse();
        exchange.getAttributes().put(GatewayAttributes.BLOCK_REASON, jsonResult.getMsg());
        response.setStatusCode(status);
        response.getHeaders().setContentType(contentType);
        DataBuffer dataBuffer = response.bufferFactory().wrap(JSON.toJSONString(jsonResult, JSONWriter.Feature.WriteNulls).getBytes());
        return response.writeWith(Mono.just(dataBuffer));
    }
}
