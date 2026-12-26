package com.anyfork.common.core.utils.ip;

import java.util.Arrays;

/**
 * IPv6 工具类。
 * <p>
 * 1 判断字符串是否是合法的ipv6，支持标准、压缩，前导零以及内嵌内嵌IPv4解析（如 {@code ::ffff:192.168.1.1}）
 * 2 支持ipv6字符串转long[],long[]转ipv6地址
 * 3 支持高低64位long[]转RFC 5952 压缩形式的 IPv6 文本。（如{@code 2001:db8::1}）、
 * 4 支持将高/低 64 位转换为完整 8 段、去前导零的 IPv6 文本。如 {@code 2001:db8:0:0:0:0:0:1}
 * 5 支持将高/低 64 位转换为完整 8 段、每段补足 4 位的 IPv6 文本。如 {@code 2001:0db8:0000:0000:0000:0000:0000:0001}
 * </p>
 * 本类为无状态工具类，所有方法线程安全。
 */
public final class Ipv6Utils {

    /**
     * IPv6 地址固定由 8 个 hextet（16 位段）组成
     */
    private static final int HEXTET_COUNT = 8;

    /**
     * IPv6 文本表示的最大长度：8*4 + 7 个冒号 = 39，含内嵌 IPv4 时最长 45
     */
    private static final int MAX_LEN = 45;

    private Ipv6Utils() {
    }

    /**
     * 校验字符串是否为合法的 IPv6 地址。
     *
     * @param ip 待校验的地址文本，允许为 null
     * @return 合法返回 true；null、空串、格式错误均返回 false
     */
    public static boolean isValidIPv6(String ip) {
        return parseIpv6ToHextets(ip) != null;
    }

    /**
     * 将IPv6文本解析为8个hextet字符串数组
     *
     * @param ip IPv6 地址文本
     * @return 长度为8的hextet数组（保留原始大小写与前导零）；非法返回 null
     */
    private static String[] parseIpv6ToHextets(String ip) {
        if (ip == null || ip.isEmpty()) {
            return null;
        }
        int len = ip.length();
        if (len < 2 || len > MAX_LEN) {
            return null;
        }
        String normalized = ip;
        // 内嵌 IPv4：把末尾 a.b.c.d 换成两个 hextet，后续统一按纯 IPv6 处理
        if (ip.indexOf('.') >= 0) {
            int lastColon = ip.lastIndexOf(':');
            if (lastColon < 0) {
                return null;
            }
            String ipv4Part = ip.substring(lastColon + 1);
            //解析内嵌IPv4文本，合法返回4个字节值，非法返回 null。
            int[] v4 = parseEmbeddedIPv4(ipv4Part);
            if (v4 == null) {
                return null;
            }
            int h1 = (v4[0] << 8) | v4[1];
            int h2 = (v4[2] << 8) | v4[3];
            normalized = ip.substring(0, lastColon + 1) +
                    Integer.toHexString(h1) + ':' +
                    Integer.toHexString(h2);
        }
        // 字符集校验：只允许十六进制字符与冒号，提前拦截非法输入
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')
                    || (c >= 'A' && c <= 'F') || c == ':')) {
                return null;
            }
        }

        int dc = normalized.indexOf("::");
        if (dc >= 0) {
            // 只允许出现一次 "::"
            if (normalized.indexOf("::", dc + 2) >= 0) {
                return null;
            }
            String left = normalized.substring(0, dc);
            String right = normalized.substring(dc + 2);
            String[] leftParts = left.isEmpty() ? new String[0] : left.split(":", -1);
            String[] rightParts = right.isEmpty() ? new String[0] : right.split(":", -1);
            // "::" 至少压缩一组 0，故两侧段数之和不得超过 7
            if (leftParts.length + rightParts.length > HEXTET_COUNT - 1) {
                return null;
            }
            String[] result = new String[HEXTET_COUNT];
            System.arraycopy(leftParts, 0, result, 0, leftParts.length);
            Arrays.fill(result, leftParts.length, HEXTET_COUNT - rightParts.length, "0");
            System.arraycopy(rightParts, 0, result, HEXTET_COUNT - rightParts.length, rightParts.length);
            for (String h : result) {
                if (!isValidHextet(h)) {
                    return null;
                }
            }
            return result;
        }

        // 无 "::" 时必须恰好 8 段
        String[] parts = normalized.split(":", -1);
        if (parts.length != HEXTET_COUNT) {
            return null;
        }
        for (String h : parts) {
            if (!isValidHextet(h)) {
                return null;
            }
        }
        return parts;
    }

    /**
     * 校验单个 hextet 是否合法。
     *
     * @param hextet 单个 16 位段文本
     * @return 长度 1~4 且全为十六进制字符时返回 true
     */
    private static boolean isValidHextet(String hextet) {
        if (hextet == null || hextet.isEmpty() || hextet.length() > 4) {
            return false;
        }
        for (int i = 0; i < hextet.length(); i++) {
            char c = hextet.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F'))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 解析内嵌IPv4文本，合法返回4个字节值，非法返回 null。
     * <p>
     * 严格模式：每段 0~255，禁止前导零（如 {@code 01}），禁止空段与多余的点。
     * </p>
     *
     * @param ip 形如 {@code a.b.c.d} 的 IPv4 文本
     * @return 长度为 4 的字节数组；非法返回 null
     */
    private static int[] parseEmbeddedIPv4(String ip) {
        int[] out = new int[4];
        int idx = 0;
        int val = 0;
        int segLen = 0;
        for (int i = 0; i < ip.length(); i++) {
            char c = ip.charAt(i);
            if (c == '.') {
                // 空段，或长度大于 1 且以 '0' 开头（前导零）均非法
                if (segLen == 0 || (segLen > 1 && ip.charAt(i - segLen) == '0')) {
                    return null;
                }
                // 先判越界再赋值：第 4 个点出现时 idx 已为 3，说明点过多
                if (idx == 4) {
                    return null;
                }
                out[idx++] = val;
                val = 0;
                segLen = 0;
            } else if (c >= '0' && c <= '9') {
                val = val * 10 + (c - '0');
                if (++segLen > 3 || val > 255) {
                    return null;
                }
            } else {
                return null;
            }
        }
        // 收尾校验：必须恰好 3 个点、末段非空且无前导零
        if (idx != 3 || segLen == 0 || (segLen > 1 && ip.charAt(ip.length() - segLen) == '0')) {
            return null;
        }
        out[3] = val;
        return out;
    }

    /**
     * 按 RFC 5952 压缩 hextet 数组：最长连续零段压成 {@code ::}，等长时取最靠前的一段。
     *
     * @param hextets 长度为 8 的 hextet 数组，每段须为去前导零的小写形式，"0" 表示零段
     * @return 压缩后的 IPv6 文本
     */
    private static String compressHextets(String[] hextets) {
        int bestStart = -1;
        int bestLen = 0;
        int curStart = -1;
        int curLen = 0;
        for (int i = 0; i < HEXTET_COUNT; i++) {
            if (isZeroHextet(hextets[i])) {
                if (curStart < 0) {
                    curStart = i;
                    curLen = 1;
                } else {
                    curLen++;
                }
                // 严格大于：等长时保留更靠前的段
                if (curLen > bestLen) {
                    bestLen = curLen;
                    bestStart = curStart;
                }
            } else {
                curStart = -1;
                curLen = 0;
            }
        }
        // 单个零段不压缩，RFC 5952 要求至少 2 段才可用 "::"
        if (bestLen < 2) {
            return String.join(":", hextets);
        }
        StringBuilder sb = new StringBuilder(39);
        for (int i = 0; i < bestStart; i++) {
            if (i > 0) {
                sb.append(':');
            }
            sb.append(hextets[i]);
        }
        sb.append("::");
        for (int i = bestStart + bestLen; i < HEXTET_COUNT; i++) {
            if (i > bestStart + bestLen) {
                sb.append(':');
            }
            sb.append(hextets[i]);
        }
        return sb.toString();
    }

    /**
     * 判断 hextet 是否全为零。
     *
     * @param h hextet 文本，兼容 "0" 与 "0000" 两种写法
     * @return 全为字符 '0' 且非空时返回 true
     */
    private static boolean isZeroHextet(String h) {
        for (int i = 0; i < h.length(); i++) {
            if (h.charAt(i) != '0') {
                return false;
            }
        }
        return !h.isEmpty();
    }

    /**
     * 将单个 hextet 文本解析为 16 位整数值。
     *
     * @param h hextet 文本
     * @return 0~65535 的整数值
     */
    private static int parseHextet(String h) {
        int v = 0;
        for (int i = 0; i < h.length(); i++) {
            char c = h.charAt(i);
            // c | 0x20 将大写字母统一转小写，省去分支判断
            int d = (c <= '9') ? c - '0' : (c | 0x20) - 'a' + 10;
            v = (v << 4) | d;
        }
        return v;
    }

    /**
     * 将高/低 64 位拆成 8 个去前导零的小写 hextet。
     *
     * @param high 高 64 位
     * @param low  低 64 位
     * @return 长度为 8 的 hextet 数组
     */
    private static String[] toHextets(long high, long low) {
        String[] out = new String[HEXTET_COUNT];
        for (int i = 0; i < 4; i++) {
            out[i] = Integer.toHexString((int) ((high >>> (48 - i * 16)) & 0xFFFF));
        }
        for (int i = 0; i < 4; i++) {
            out[4 + i] = Integer.toHexString((int) ((low >>> (48 - i * 16)) & 0xFFFF));
        }
        return out;
    }

    /**
     * 将去前导零的 hextet 左补 '0' 至 4 位后写入 StringBuilder。
     * <p>
     * 手写补零避免 {@code String.format} 的格式化开销。
     * </p>
     *
     * @param sb 目标缓冲区
     * @param h  去前导零的 hextet 文本
     */
    private static void appendHex4(StringBuilder sb, String h) {
        int pad = 4 - h.length();
        sb.repeat("0", Math.max(0, pad));
        sb.append(h);
    }

    /**
     * 将高/低 64 位转换为 RFC 5952 压缩形式的 IPv6 文本。
     *
     * @param high 高 64 位
     * @param low  低 64 位
     * @return 压缩后的 IPv6 文本，如 {@code 2001:db8::1}
     */
    public static String longArrayToCompressIpv6(long high, long low) {
        return compressHextets(toHextets(high, low));
    }

    /**
     * 将高/低 64 位转换为完整 8 段、去前导零的 IPv6 文本。
     *
     * @param high 高 64 位
     * @param low  低 64 位
     * @return 完整 IPv6 文本，如 {@code 2001:db8:0:0:0:0:0:1}
     */
    public static String longArrayToFullIpv6WithoutLeadingZero(long high, long low) {
        return String.join(":", toHextets(high, low));
    }

    /**
     * 将高/低 64 位转换为完整 8 段、每段补足 4 位的 IPv6 文本。
     *
     * @param high 高 64 位
     * @param low  低 64 位
     * @return 完整 IPv6 文本，如 {@code 2001:0db8:0000:0000:0000:0000:0000:0001}
     */
    public static String longArrayToFullIpv6WithLeadingZero(long high, long low) {
        String[] hs = toHextets(high, low);
        StringBuilder sb = new StringBuilder(39);
        for (int i = 0; i < HEXTET_COUNT; i++) {
            if (i > 0) {
                sb.append(':');
            }
            appendHex4(sb, hs[i]);
        }
        return sb.toString();
    }

    /**
     * 将 IPv6 文本转换为高 64 位与低 64 位两个 long。
     *
     * @param ipv6 IPv6 地址文本
     * @return 长度为 2 的数组，[0] 为高 64 位，[1] 为低 64 位
     * @throws IllegalArgumentException 地址非法时抛出
     */
    public static long[] ipv6ToLongArray(String ipv6) {
        String[] hextets = parseIpv6ToHextets(ipv6);
        if (hextets == null) {
            throw new IllegalArgumentException("Invalid IPv6 address: " + ipv6);
        }
        long high = 0L;
        long low = 0L;
        for (int i = 0; i < 4; i++) {
            high = (high << 16) | parseHextet(hextets[i]);
        }
        for (int i = 4; i < 8; i++) {
            low = (low << 16) | parseHextet(hextets[i]);
        }
        return new long[]{high, low};
    }
}