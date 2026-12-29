package com.anyfork.gateway.config.properties;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 全局UID黑名单属性映射
 */
@Component
@ConfigurationProperties(prefix = "anyfork.global.uid.black")
public class GlobalUidBlackProperties {

    /**
     * 是否开启全局黑名单
     */
    @Getter
    @Setter
    private boolean enabled = false;

    /**
     * uid黑名单
     */
    @Getter
    private volatile Set<String> blackList = Collections.emptySet();


    public void setBlackList(List<String> uidList) {
        if (uidList == null || uidList.isEmpty()) {
            this.blackList = Collections.emptySet();
            return;
        }
        this.blackList = Set.copyOf(uidList.stream().filter(StringUtils::hasText).collect(Collectors.toSet()));
    }
}
