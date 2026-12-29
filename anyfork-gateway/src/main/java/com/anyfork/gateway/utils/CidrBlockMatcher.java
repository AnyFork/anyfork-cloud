package com.anyfork.common.core.utils;

import com.anyfork.common.core.utils.ip.Ipv4Utils;
import com.anyfork.common.core.utils.ip.Ipv6Utils;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;

/**
 * 极致性能双栈CIDR/IP黑名单匹配器
 * <p>
 * 特点：
 * 1. 纯原始类型数组存储，无对象包装
 * 2. 运行时零内存分配 (Zero-Allocation)
 * 3. 预计算掩码，CPU 缓存友好
 * 4. 修复了 CIDR 解析丢失和异常驱动分流的性能陷阱
 */
@Slf4j
public class CidrBlockMatcher {

    /**
     * IPv4 平行数组，分别存放ipv4网络，子网掩码，ipv4数量
     */
    private final long[] ipv4Networks;
    private final long[] ipv4Masks;
    private final int ipv4Count;

    /**
     * IPv6 平行数组，分别存放ipv6高64位，低64位，高位掩码，低位掩码，ipv6数量
     */
    private final long[] ipv6Highs;
    private final long[] ipv6Lows;
    private final long[] ipv6HighMasks;
    private final long[] ipv6LowMasks;
    private final int ipv6Count;

    /**
     * 构造函数：一次性解析所有规则
     *
     * @param mixedList IP 或 CIDR 字符串列表
     */
    public CidrBlockMatcher(List<String> mixedList) {
        // 初始容量预估，避免频繁扩容
        int initialCap = mixedList == null ? 0 : mixedList.size();
        long[] v4NetsTmp = new long[initialCap > 0 ? initialCap : 16];
        long[] v4MasksTmp = new long[initialCap > 0 ? initialCap : 16];
        int v4Size = 0;

        long[] v6HighsTmp = new long[initialCap > 0 ? initialCap : 16];
        long[] v6LowsTmp = new long[initialCap > 0 ? initialCap : 16];
        long[] v6HighMasksTmp = new long[initialCap > 0 ? initialCap : 16];
        long[] v6LowMasksTmp = new long[initialCap > 0 ? initialCap : 16];
        int v6Size = 0;

        if (mixedList != null) {
            for (String item : mixedList) {
                if (item == null || item.isEmpty()) continue;
                try {
                    // 尝试解析并添加到临时数组
                    ParseResult result = parseRule(item);
                    if (result.isIpv4) {
                        // IPv4 数组扩容检查
                        if (v4Size == v4NetsTmp.length) {
                            int newCap = v4NetsTmp.length << 1;
                            v4NetsTmp = Arrays.copyOf(v4NetsTmp, newCap);
                            v4MasksTmp = Arrays.copyOf(v4MasksTmp, newCap);
                        }
                        // IPv4 存在 low 中
                        v4NetsTmp[v4Size] = result.networkLow;
                        v4MasksTmp[v4Size] = result.maskLow;
                        v4Size++;
                    } else {
                        // IPv6 数组扩容检查
                        if (v6Size == v6HighsTmp.length) {
                            int newCap = v6HighsTmp.length << 1;
                            v6HighsTmp = Arrays.copyOf(v6HighsTmp, newCap);
                            v6LowsTmp = Arrays.copyOf(v6LowsTmp, newCap);
                            v6HighMasksTmp = Arrays.copyOf(v6HighMasksTmp, newCap);
                            v6LowMasksTmp = Arrays.copyOf(v6LowMasksTmp, newCap);
                        }
                        v6HighsTmp[v6Size] = result.networkHigh;
                        v6LowsTmp[v6Size] = result.networkLow;
                        v6HighMasksTmp[v6Size] = result.maskHigh;
                        v6LowMasksTmp[v6Size] = result.maskLow;
                        v6Size++;
                    }
                } catch (Exception e) {
                    log.warn("忽略无效 IP/CIDR 规则: {}, 原因: {}", item, e.getMessage());
                }
            }
        }

        // 截断数组至实际大小，节省内存并提高遍历效率
        this.ipv4Count = v4Size;
        this.ipv4Networks = Arrays.copyOf(v4NetsTmp, v4Size);
        this.ipv4Masks = Arrays.copyOf(v4MasksTmp, v4Size);

        this.ipv6Count = v6Size;
        this.ipv6Highs = Arrays.copyOf(v6HighsTmp, v6Size);
        this.ipv6Lows = Arrays.copyOf(v6LowsTmp, v6Size);
        this.ipv6HighMasks = Arrays.copyOf(v6HighMasksTmp, v6Size);
        this.ipv6LowMasks = Arrays.copyOf(v6LowMasksTmp, v6Size);
    }

    /**
     * 核心匹配方法：零对象创建，无异常开销
     */
    public boolean matches(String ipStr) {
        if (ipStr == null || ipStr.isEmpty()) {
            return false;
        }
        // 快速分流：IPv6 必然包含 ':'，IPv4 不包含
        if (ipStr.indexOf(':') >= 0) {
            return matchIpv6(ipStr);
        } else {
            return matchIpv4(ipStr);
        }
    }

    /**
     * 获取UltraFastZeroAllocMatcher初始化成功信息
     *
     * @return String
     */
    public String getInitInfo() {
        return String.format("IPv4=%d, IPv6=%d", this.ipv4Count, this.ipv6Count);
    }

    /**
     * 判断是否为空
     * @return
     */
    public boolean isEmpty() {
        return this.ipv4Count == 0 && this.ipv6Count == 0;
    }

    /**
     * 判断Ipv4名单列表或者CIDR网段中是否存在给定的Ipv4
     *
     * @param ipv4Str ip地址
     * @return true 存在  false 不存在
     */
    private boolean matchIpv4(String ipv4Str) {
        // 快速格式校验，避免后续解析开销
        if (!Ipv4Utils.isValidIPv4(ipv4Str)) {
            return false;
        }
        long ipInt = Ipv4Utils.ipv4ToLong(ipv4Str);
        for (int i = 0; i < ipv4Count; i++) {
            // 纯位运算
            if ((ipInt & ipv4Masks[i]) == ipv4Networks[i]) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断Ipv6名单列表或者CIDR网段中是否存在给定的Ipv6
     *
     * @param ipv6Str ip地址
     * @return true 存在  false 不存在
     */
    private boolean matchIpv6(String ipv6Str) {
        if (!Ipv6Utils.isValidIPv6(ipv6Str)) {
            return false;
        }
        // 注意：这里假设 Ipv6Utils.ipv6ToLongArray 返回的是 [high, low]
        // 如果该方法内部有 new long[]，严格来说不是零分配，但这是解析库的限制
        // 极致优化需修改 Ipv6Utils 支持传入 long[2] 复用
        long[] ipLongs = Ipv6Utils.ipv6ToLongArray(ipv6Str);
        long ipHigh = ipLongs[0];
        long ipLow = ipLongs[1];
        for (int i = 0; i < ipv6Count; i++) {
            // 使用预计算的掩码，直接比较
            if ((ipHigh & ipv6HighMasks[i]) == ipv6Highs[i] && (ipLow & ipv6LowMasks[i]) == ipv6Lows[i]) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析结果封装，避免多返回值带来的数组创建
     */
    private static class ParseResult {
        boolean isIpv4;
        long networkHigh;
        long networkLow;
        long maskHigh;
        long maskLow;
    }

    /**
     * 解析ip地址或者CIDR网段
     *
     * @param input ip地址或者CIDR网段
     * @return ParseResult
     */
    private ParseResult parseRule(String input) {
        ParseResult res = new ParseResult();
        String ipPart = input;
        int prefixLen = -1;
        // 1. 分离 IP 和前缀长度
        int slashIndex = input.indexOf('/');
        if (slashIndex != -1) {
            ipPart = input.substring(0, slashIndex);
            try {
                prefixLen = Integer.parseInt(input.substring(slashIndex + 1));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("非法前缀长度: " + input.substring(slashIndex + 1));
            }
        }
        // 2. 判断 IP 类型并解析
        if (Ipv4Utils.isValidIPv4(ipPart)) {
            res.isIpv4 = true;
            if (prefixLen == -1) prefixLen = 32;
            if (prefixLen < 0 || prefixLen > 32) {
                throw new IllegalArgumentException("IPv4 前缀长度越界: " + prefixLen);
            }
            long ipInt = Ipv4Utils.ipv4ToLong(ipPart);
            // 计算掩码：注意使用 long 移位，避免 int 溢出问题
            long mask = prefixLen == 0 ? 0L : (0xFFFFFFFFL << (32 - prefixLen)) & 0xFFFFFFFFL;
            res.networkLow = ipInt & mask;
            res.maskLow = mask;
        } else if (Ipv6Utils.isValidIPv6(ipPart)) {
            res.isIpv4 = false;
            if (prefixLen == -1) prefixLen = 128;
            if (prefixLen < 0 || prefixLen > 128) {
                throw new IllegalArgumentException("IPv6 前缀长度越界: " + prefixLen);
            }
            long[] longs = Ipv6Utils.ipv6ToLongArray(ipPart);
            long netHigh = longs[0];
            long netLow = longs[1];
            long maskHigh, maskLow;
            if (prefixLen == 0) {
                maskHigh = 0L;
                maskLow = 0L;
                netHigh = 0L;
                netLow = 0L;
            } else if (prefixLen <= 64) {
                // 掩码只在 High 部分
                maskHigh = (~0L) << (64 - prefixLen);
                maskLow = 0L;
                netHigh &= maskHigh;
                // 低64位必须清零
                netLow = 0L;
            } else {
                // 掩码跨越 High 和 Low,High 全匹配
                maskHigh = ~0L;
                int lowPrefixLen = prefixLen - 64;
                maskLow = (~0L) << (64 - lowPrefixLen);
                netLow &= maskLow;
            }
            res.networkHigh = netHigh;
            res.networkLow = netLow;
            res.maskHigh = maskHigh;
            res.maskLow = maskLow;
        } else {
            throw new IllegalArgumentException("非法 IP 地址格式: " + ipPart);
        }
        return res;
    }
}
