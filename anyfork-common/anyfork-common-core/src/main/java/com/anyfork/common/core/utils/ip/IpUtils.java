package com.anyfork.common.core.utils.ip;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.*;

/**
 * IP 地址工具类
 * 用于从 HttpServletRequest / ServerHttpRequest 获取客户端真实 IP 地址。
 * 安全说明：
 * 只有请求来源属于 TRUSTED_PROXY_SEGMENTS 可信代理网段，才解析 X-Forwarded-For / X-Real-IP；
 * 公网直连时，直接使用远端连接地址，防止伪造 header。
 */
@Slf4j
public final class IpUtils {

    private static final String UNKNOWN = "unknown";
    private static final String LOCALHOST_IPV4 = "127.0.0.1";
    private static final String LOCALHOST_IPV6 = "0:0:0:0:0:0:0:1";
    private static final String IPV6_LOCALHOST_COMPRESSED = "::1";

    /**
     * 可信代理网段：只有从这些 IP 过来的请求，才信任代理头
     * 根据你的 Nginx / 网关部署修改
     */
    private static final Set<String> TRUSTED_PROXY_PREFIXES = new HashSet<>(Arrays.asList(
            "10.", "192.168.", "172.16.", "172.17.", "172.18.", "172.19.",
            "172.20.", "172.21.", "172.22.", "172.23.", "172.24.", "172.25.",
            "172.26.", "172.27.", "172.28.", "172.29.", "172.30.", "172.31."
    ));

    private IpUtils() {
    }

    /**
     * 获取客户端IP,WebFlux 版本
     *
     * @param request ServerHttpRequest
     * @return 客户端IP
     */
    public static String getClientIp(ServerHttpRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        String remoteAddr = null;
        if (request.getRemoteAddress() != null) {
            remoteAddr = request.getRemoteAddress().getAddress().getHostAddress();
        }
        // 非可信代理，直接返回远端地址，不解析代理头，防伪造
        if (!isTrustedProxy(remoteAddr)) {
            return normalizeIp(remoteAddr);
        }
        // 获取请求头
        HttpHeaders headers = request.getHeaders();
        String ip;
        // 1. X-Real-IP，WebFlux 取第一个
        ip = firstHeaderValue(headers, "X-Real-IP");
        if (isValidIp(ip)) {
            return normalizeIp(ip);
        }
        // 2. X-Forwarded-For，取最左侧原始客户端 IP
        ip = firstHeaderValue(headers, "X-Forwarded-For");
        if (isValidIp(ip)) {
            String[] ips = ip.split(",");
            for (String strIp : ips) {
                String trimmedIp = strIp.trim();
                if (isValidIp(trimmedIp)) {
                    return normalizeIp(trimmedIp);
                }
            }
        }
        // 3. 兼容旧代理头
        ip = firstHeaderValue(headers, "Proxy-Client-IP");
        if (isValidIp(ip)) {
            return normalizeIp(ip);
        }
        ip = firstHeaderValue(headers, "WL-Proxy-Client-IP");
        if (isValidIp(ip)) {
            return normalizeIp(ip);
        }
        // 4. 回退
        return normalizeIp(remoteAddr);
    }

    /**
     * 获取客户端ip,MVC Servlet 版本
     *
     * @param request HttpServletRequest
     * @return 客户端ip
     */
    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        String remoteAddr = request.getRemoteAddr();
        if (!isTrustedProxy(remoteAddr)) {
            return normalizeIp(remoteAddr);
        }
        String ip;
        // 1. X-Real-IP，WebFlux 取第一个
        ip = request.getHeader("X-Real-IP");
        if (isValidIp(ip)) {
            return normalizeIp(ip);
        }
        // 2. X-Forwarded-For，取最左侧原始客户端 IP
        ip = request.getHeader("X-Forwarded-For");
        if (isValidIp(ip)) {
            String[] ips = ip.split(",");
            for (String strIp : ips) {
                String trimmedIp = strIp.trim();
                if (isValidIp(trimmedIp)) {
                    return normalizeIp(trimmedIp);
                }
            }
        }
        // 3. 兼容旧代理头
        ip = request.getHeader("Proxy-Client-IP");
        if (isValidIp(ip)) {
            return normalizeIp(ip);
        }
        ip = request.getHeader("WL-Proxy-Client-IP");
        if (isValidIp(ip)) {
            return normalizeIp(ip);
        }
        // 4 回退
        return normalizeIp(remoteAddr);
    }

    /**
     * WebFlux获取header第一个值
     */
    private static String firstHeaderValue(HttpHeaders headers, String name) {
        List<String> list = headers.get(name);
        return list == null || list.isEmpty() ? null : list.getFirst();
    }

    /**
     * 判断来源是否是可信代理，决定是否信任代理头
     *
     * @param ip ip地址
     * @return boolean
     */
    private static boolean isTrustedProxy(String ip) {
        if (ip == null) {
            return false;
        }
        for (String prefix : TRUSTED_PROXY_PREFIXES) {
            if (ip.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * ip有效性校验，严格判断是否IPV4和IPV6：非空，不是 unknown
     * @param ip 需要校验的ip
     * @return boolean
     */
    private static boolean isValidIp(String ip) {
        return Ipv4Utils.isValidIPv4(ip) || Ipv6Utils.isValidIPv6(ip);
    }

    /**
     * IP 标准化，::ffff:192.168.1.1 -> 192.168.1.1
     *
     * @param ip ip地址
     * @return 标准化ip
     */
    private static String normalizeIp(String ip) {
        if (ip == null) {
            return UNKNOWN;
        }
        ip = ip.trim();
        if (ip.startsWith("::ffff:")) {
            return ip.substring(7);
        }
        return ip;
    }

    /**
     * 获取本机网卡非回环 IPv4
     * 按需调用：不再默认自动替换 localhost，避免日志失真
     */
    public static String getLocalHostActualIp() {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface ni = networkInterfaces.nextElement();
                if (ni.isLoopback() || !ni.isUp() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof java.net.Inet4Address) {
                        String hostAddress = addr.getHostAddress();
                        if (!LOCALHOST_IPV4.equals(hostAddress)) {
                            return hostAddress;
                        }
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (SocketException | java.net.UnknownHostException e) {
            log.warn("Failed to get local host actual IP", e);
            return LOCALHOST_IPV4;
        }
    }
}
