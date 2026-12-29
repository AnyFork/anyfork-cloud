package com.anyfork.gateway.config.properties;

import com.anyfork.gateway.utils.UrlPathResolver;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.util.pattern.PathPattern;

/**
 * 全局URL黑名单属性映射类
 */
@Component
@ConfigurationProperties(prefix = "anyfork.global.url.black")
@Slf4j
public class GlobalUrlBlackProperties {

    /**
     * 是否开启全局黑名单
     */
    @Setter
    @Getter
    private boolean enabled = false;

    /**
     * URL黑名单
     */
    @Getter
    private volatile List<String> blackList;

    /**
     * 路径匹配器
     */
    @Getter
    private volatile List<PathPattern> patterns = Collections.emptyList();

    public void setBlackList(List<String> urlList) {
        this.blackList = urlList;
        this.patterns = List.copyOf(UrlPathResolver.resolve(urlList));
    }
}
