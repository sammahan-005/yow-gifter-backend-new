package com.yowyob.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "yowyob.elasticsearch")
public record ElasticsearchRuntimeProperties(String uri) {
}
