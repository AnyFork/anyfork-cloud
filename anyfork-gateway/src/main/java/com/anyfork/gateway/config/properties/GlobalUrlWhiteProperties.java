package com.anyfork.gateway.config.properties;

import com.anyfork.common.core.utils.UltraFastZeroAllocMatcher;
import com.anyfork.gateway.enums.IpControlMode;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 全局白名单属性映射类，nacos config 导入的配置任意一处发生变更时，GlobalWhiteIpProperties Bean会重新初始化
 */
@Component
@ConfigurationProperties(prefix = "anyfork.global.ip.white")
@Slf4j
public class GlobalWhiteIpProperties {

    /**
     * 是否开启全局白名单
     */
    @Getter
    @Setter
    private Boolean enabled = Boolean.FALSE;

    /**
     * 白名单过滤规则
     */
    @Getter
    @Setter
    private IpControlMode mode = IpControlMode.PASS;

    /**
     * ip白名单
     */
    @Getter
    @Setter
    private List<String> ipList;

    /**
     * 白名单匹配器
     */
    @Getter
    private UltraFastZeroAllocMatcher matcher;


    /**
     * 上一次白名单enabled
     */
    private Boolean lastEnabled = Boolean.FALSE;

    /**
     * 上一次白名单ipList
     */
    private List<String> lastIpList;

    /**
     * 设置白名单matcher,保证幂等性,避免配置文件刷新，重复创建问题
     */
    @PostConstruct
    private void setMatcher() {
        // 构建白名单
        boolean whiteSame = Objects.equals(enabled, lastEnabled) && Objects.equals(ipList, lastIpList);
        if (!whiteSame) {
            lastEnabled = enabled;
            lastIpList = ipList == null ? null : new ArrayList<>(ipList);
            if (!Boolean.TRUE.equals(enabled) || ipList == null || ipList.isEmpty()) {
                this.matcher = null;
                log.info("全局白名单：关闭或列表为空，matcher 移除");
            } else {
                this.matcher = new UltraFastZeroAllocMatcher(ipList);
                log.info("全局白名单更新，构建matcher信息：{}", this.matcher.getInitInfo());
            }
        }
    }
}
