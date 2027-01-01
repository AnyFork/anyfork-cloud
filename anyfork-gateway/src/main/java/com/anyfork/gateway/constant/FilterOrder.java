package com.anyfork.gateway.constant;

public final class FilterOrder {
    /**
     * 全局访问日志过滤器排序值
     */
    public static int ACCESS_LOGS_ORDER = -700;

    /**
     * 全局IP黑名单过滤器排序值
     */
    public static int IP_BLACK_ORDER = -600;

    /**
     * 全局url黑名单过滤器排序值
     */
    public static int URL_BLACK_ORDER = -500;


    /**
     * 全局OpenApi过滤器排序值
     */
    public static int OPEN_API_MODIFY_ORDER = -450;

    /**
     * 全局认证过滤器排序值
     */
    public static int AUTH_ORDER = -400;

    /**
     * 全局uid黑名单过滤器排序值
     */
    public static int UID_BLACK_ORDER = -300;

    /**
     * 路由白名单排序值
     */
    public static int ROUTE_WHITE_ORDER = -200;
}
