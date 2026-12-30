package com.anyfork.common.core.domain;

import com.anyfork.common.core.enums.ResponseEnum;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public final class JsonResult<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 响应码
     */
    private int code;

    /**
     * 响应消息
     */
    private String msg;

    /**
     * 响应数据
     */
    private T data;

    /**
     * 时间戳
     */
    private long timestamp;

    /**
     * 是否成功
     */
    private boolean success;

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

    private static <T> JsonResult<T> result(int code, String msg, T data, boolean success) {
        return JsonResult.<T>builder().code(code).msg(msg).data(data).success(success).timestamp(System.currentTimeMillis()).build();
    }
}
