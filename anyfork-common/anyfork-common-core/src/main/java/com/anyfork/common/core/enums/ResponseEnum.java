package com.anyfork.common.core.enums;

import lombok.Getter;

/**
 * 响应结果枚举类
 */
@Getter
public enum ResponseEnum {
    SUCCESS(200,"操作成功!"),
    ACCESS_DENIED(403,"访问受限,拒绝访问!"),
    SERVICE_NOT_FOUND(404,"访问资源不存在!"),
    ERROR(500,"操作失败!"),
    SERVICE_UNAVAILABLE(503,"服务暂不可用");
    /**
     * 响应码
     */
    private final int code;
    /**
     * 响应消息
     */
    private final String msg;

    ResponseEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
