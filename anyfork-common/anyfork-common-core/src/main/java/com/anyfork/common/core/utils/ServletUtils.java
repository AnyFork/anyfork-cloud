package com.anyfork.common.core.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.anyfork.common.core.domain.JsonResult;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import reactor.core.publisher.Mono;

/**
 * 客户端工具类
 */
public class ServletUtils {

    /**
     * 设置webflux模型响应
     *
     * @param response    ServerHttpResponse
     * @param contentType content-type
     * @param status      http状态码
     * @param jsonResult  响应对象
     * @return Mono<Void>
     */
    public static Mono<Void> webFluxRespWriter(ServerHttpResponse response, MediaType contentType, HttpStatus status, JsonResult<?> jsonResult) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(contentType);
        DataBuffer dataBuffer = response.bufferFactory().wrap(JSON.toJSONString(jsonResult, JSONWriter.Feature.WriteNulls).getBytes());
        return response.writeWith(Mono.just(dataBuffer));
    }
}
