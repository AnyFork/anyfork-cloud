package com.anyfork.gateway.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

@Slf4j
public class UrlPathResolver {

    private static final PathPatternParser PARSER = new PathPatternParser();

    public static List<PathPattern> resolve(List<String> urls) {
        if (ObjectUtils.isEmpty(urls)) {
            return Collections.emptyList();
        }
        List<PathPattern> newPatterns = new ArrayList<>(urls.size());
        if (ObjectUtils.isNotEmpty(urls)) {
            newPatterns = new ArrayList<>(urls.size());
            for (String url : urls) {
                try {
                    newPatterns.add(PARSER.parse(url));
                } catch (Exception e) {
                    log.warn("非法URL模式，已跳过: {}", url, e);
                }
            }
        }
        return newPatterns;
    }
}
