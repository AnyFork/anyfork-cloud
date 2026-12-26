package com.anyfork.gateway.enums;

/**
 * IP访问控制枚举
 */
public enum IpControlMode {

    /**
     * 准入：命中放行，其余拒绝（白名单强管控）
     */
    ACCESS,
    /**
     * 豁免：命中直接放行，继续后面其他过滤器
     */
    PASS
}
