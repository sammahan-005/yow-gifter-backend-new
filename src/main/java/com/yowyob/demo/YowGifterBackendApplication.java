package com.yowyob.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class YowGifterBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(YowGifterBackendApplication.class, args);
    }
}

