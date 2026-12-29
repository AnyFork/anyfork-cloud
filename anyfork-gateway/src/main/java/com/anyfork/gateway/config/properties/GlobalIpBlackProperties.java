package com.anyfork.gateway.config.properties;

import com.anyfork.common.core.utils.CidrBlockMatcher;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 全局黑名单属性映射类
 */
@Component
@ConfigurationProperties(prefix = "anyfork.global.ip.black")
@Slf4j
public class GlobalIpBlackProperties {

    /**
     * 是否开启全局黑名单
     */
    @Getter
    @Setter
    private boolean enabled = false;

    /**
     * ip黑名单
     */
    @Getter
    private volatile List<String> blackList;

    /**
     * 黑名单匹配器
     */
    @Getter
    private volatile CidrBlockMatcher matcher = new CidrBlockMatcher(Collections.emptyList());

    public void setBlackList(List<String> ipList) {
        this.blackList = ipList == null ? Collections.emptyList() : List.copyOf(ipList);
        this.matcher = new CidrBlockMatcher(this.blackList);
    }
}
