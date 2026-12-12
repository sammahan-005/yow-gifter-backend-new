package com.yowyob.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "yowyob.kafka")
public record KafkaRuntimeProperties(String bootstrapServers, String groupId) {
}
