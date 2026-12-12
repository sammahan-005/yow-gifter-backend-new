package com.yowyob.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "yowyob.redis")
public record RedisRuntimeProperties(String host, int port) {
}
