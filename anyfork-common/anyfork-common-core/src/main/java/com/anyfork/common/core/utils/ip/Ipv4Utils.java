package com.anyfork.common.core.utils.ip;

/**
 * IPv4 工具类
 * 设计要点：
 * 1. 单次字符遍历完成解析与校验，无 split、无正则、无异常控制流。
 * 2. 校验与转换共用同一套解析内核，避免两处规则漂移。
 * 3. 异常路径统一出口，减少重复的字符串拼接。
 */
public final class Ipv4Utils {

    /**
     * 最短合法长度，如 0.0.0.0
     */
    private static final int IPV4_MIN_LENGTH = 7;
    /**
     * 最长合法长度，如 255.255.255.255
     */
    private static final int IPV4_MAX_LENGTH = 15;
    /**
     * 段数
     */
    private static final int SEGMENT_COUNT = 4;
    /**
     * 单段最大值
     */
    private static final int MAX_SEGMENT_VAL = 255;
    /**
     * 解析失败哨兵值，合法 IPv4 转出的 long 恒在 [0, 2^32-1]，不会撞上 -1
     */
    private static final long INVALID = -1L;

    private Ipv4Utils() {
    }

    /**
     * 严格校验 IPv4 格式是否合法。
     * 规则：非空、长度 7-15、恰好 4 段、仅数字、无前导零（"0" 本身除外）、每段 0-255。
     *
     * @param ip IPv4 字符串
     * @return true 合法 false 不合法
     */
    public static boolean isValidIPv4(String ip) {
        return parse(ip) != INVALID;
    }

    /**
     * 将 IPv4 字符串转换为 long（无符号 32 位整数）。
     *
     * @param ip IPv4 字符串
     * @return 对应的 long
     * @throws IllegalArgumentException 格式非法时抛出
     */
    public static long ipv4ToLong(String ip) {
        long result = parse(ip);
        if (result == INVALID) {
            throw new IllegalArgumentException("Invalid IPv4 address: " + ip);
        }
        return result;
    }

    /**
     * 将 long（无符号 32 位整数）转换回 IPv4 字符串。
     *
     * @param ipLong 由 ipv4ToLong 生成的 long 值
     * @return IPv4 字符串
     */
    public static String longToIpv4(long ipLong) {
        long v = ipLong & 0xFFFFFFFFL;
        return String.valueOf((v >> 24) & 0xFF) + '.' +
                ((v >> 16) & 0xFF) + '.' +
                ((v >> 8) & 0xFF) + '.' +
                (v & 0xFF);
    }

    /**
     * 解析内核：合法返回对应 long，非法返回 {@link #INVALID}。
     * 校验与转换共用此方法，保证两边规则一致。
     */
    private static long parse(String ip) {
        if (ip == null) {
            return INVALID;
        }
        int len = ip.length();
        if (len < IPV4_MIN_LENGTH || len > IPV4_MAX_LENGTH) {
            return INVALID;
        }
        long result = 0;
        int currentVal = 0;
        int segmentLen = 0;
        int dots = 0;
        boolean leadingZero = false;
        for (int i = 0; i < len; i++) {
            char c = ip.charAt(i);
            if (c == '.') {
                // segmentLen == 0 同时覆盖了开头点和连续点
                if (segmentLen == 0 || (segmentLen > 1 && leadingZero)) {
                    return INVALID;
                }
                result = (result << 8) | currentVal;
                if (++dots > SEGMENT_COUNT - 1) {
                    return INVALID;
                }
                currentVal = 0;
                segmentLen = 0;
                leadingZero = false;
            } else if (c >= '0' && c <= '9') {
                if (segmentLen == 0 && c == '0') {
                    leadingZero = true;
                } else if (leadingZero) {
                    // "01"、"00" 之类
                    return INVALID;
                }
                currentVal = currentVal * 10 + (c - '0');
                if (currentVal > MAX_SEGMENT_VAL) {
                    return INVALID;
                }
                segmentLen++;
            } else {
                return INVALID;
            }
        }
        // 收尾：最后一段不能为空，且不能带前导零
        if (segmentLen == 0 || (segmentLen > 1 && leadingZero)) {
            return INVALID;
        }
        // 必须恰好 3 个点，即 4 段
        if (dots != SEGMENT_COUNT - 1) {
            return INVALID;
        }
        return (result << 8) | currentVal;
    }
}
