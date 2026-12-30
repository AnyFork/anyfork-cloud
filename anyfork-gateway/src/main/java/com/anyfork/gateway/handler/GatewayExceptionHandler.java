package com.anyfork.gateway.handler;
import com.anyfork.common.core.record.JsonResult;
import com.anyfork.common.core.enums.ResponseEnum;
import com.anyfork.gateway.constant.GatewayAttributes;
import com.anyfork.gateway.utils.ServerHttpResponseWriter;
import java.net.ConnectException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * gateway网关全局统一异常处理器
 */
@Slf4j
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        String path = exchange.getRequest().getPath().value();
        ServerHttpResponse response = exchange.getResponse();
        String traceId = exchange.getAttribute(GatewayAttributes.TRACE_ID);
        String ip = exchange.getAttribute(GatewayAttributes.IP);
        if (response.isCommitted()) {
            log.error("响应已提交，无法处理异常 traceId={},ip={},path={}", traceId, ip, path, ex);
            return Mono.error(ex);
        }
        ResponseEnum responseEnum;
        String message;
        if (ex instanceof NoResourceFoundException) {
            responseEnum = ResponseEnum.SERVICE_NOT_FOUND;
            message = "访问资源不存在";
            log.debug("静态资源不存在 traceId={}，ip={}，path={}", traceId, ip, path);
        } else if (ex instanceof NotFoundException) {
            responseEnum = ResponseEnum.SERVICE_NOT_FOUND;
            message = "访问资源不存在";
            log.warn("网关路由/服务资源不存在 traceId={}，ip={}, path={}，msg={}", traceId, ip, path, ex.getMessage());
        } else if (ex instanceof ConnectException || ex.getCause() instanceof ConnectException) {
            responseEnum = ResponseEnum.SERVICE_UNAVAILABLE;
            message = "服务不可用";
            log.warn("下游连接失败 traceId={}，ip={}，path={}，msg={}", traceId, ip, path, ex.getMessage());
        } else if (ex instanceof ResponseStatusException esx) {
            // 其他状态异常（401/403/404 等）
            responseEnum = ResponseEnum.ERROR;
            message = esx.getReason() != null ? esx.getReason() : esx.getStatusCode().toString();
            log.warn("网关状态异常 traceId={}，ip={}，path={}，status={}，msg={}", traceId, ip, path, esx.getStatusCode().value(), message);
        } else {
            // 真正的未知异常：ERROR + 完整堆栈
            responseEnum = ResponseEnum.ERROR;
            message = "服务内部异常";
            log.error("网关未知异常 traceId={}，ip={}，path={}，type={}", traceId, ip, path, ex.getClass().getSimpleName(), ex);
        }
        // 把异常原因写到 attribute，供 AccessLogFilter 的 doFinally 记录
        exchange.getAttributes().put(GatewayAttributes.BLOCK_REASON, responseEnum.name());
        return ServerHttpResponseWriter.webFluxRespWriter(exchange, MediaType.APPLICATION_JSON, HttpStatus.OK, JsonResult.error(responseEnum, message));
    }
}
