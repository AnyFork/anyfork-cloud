package com.anyfork.common.core.record;

import com.anyfork.common.core.enums.ResponseEnum;
import java.io.Serial;
import java.io.Serializable;

/**
 * 全局统一响应体封装类
 * @param code 响应状态码
 * @param msg 响应消息体
 * @param data 响应数据
 * @param timestamp 响应时间戳
 * @param status 响应状态
 * @param <T> 返回数据泛型
 */
public record JsonResult<T>(
    /**
     *
     * 响应状态码
     */
    int code,
    /**
     * 响应消息体
     */
    String msg,
    /**
     * 响应数据
     */
    T data,
    /**
     * 响应时间戳
     */
    long timestamp,
    /**
     * 响应状态
     */
    boolean status
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static <T> JsonResult<T> success() {
        return success(null);
    }

    public static <T> JsonResult<T> success(T data) {
        return result(ResponseEnum.SUCCESS.getCode(), ResponseEnum.SUCCESS.getMsg(), data, true);
    }

    public static <T> JsonResult<T> error() {
        return result(ResponseEnum.ERROR.getCode(), ResponseEnum.ERROR.getMsg(), null, false);
    }

    public static <T> JsonResult<T> error(ResponseEnum responseEnum) {
        return result(responseEnum.getCode(), responseEnum.getMsg(), null, false);
    }

    public static <T> JsonResult<T> error(ResponseEnum responseEnum, T data) {
        return result(responseEnum.getCode(), responseEnum.getMsg(), data, false);
    }

    public static <T> JsonResult<T> error(ResponseEnum responseEnum, String msg) {
        return error(responseEnum, msg, null);
    }

    public static <T> JsonResult<T> error(ResponseEnum responseEnum, String msg, T data) {
        return result(responseEnum.getCode(), msg, data, false);
    }

    public static <T> JsonResult<T> result(ResponseEnum responseEnum, T data, boolean success) {
        return result(responseEnum.getCode(), responseEnum.getMsg(), data, success);
    }

    public static <T> JsonResult<T> result(int code, String msg, T data, boolean success) {
        return new JsonResult<>(code, msg, data, System.currentTimeMillis(), success);
    }
}
