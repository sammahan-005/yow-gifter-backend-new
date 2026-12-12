package com.yowyob.demo.adapter.out.kernel;

import com.yowyob.demo.config.KernelClientProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class KernelRestClientConfiguration {
  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  @Bean
  RestClient kernelRestClient(KernelClientProperties properties) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
    requestFactory.setReadTimeout(TIMEOUT);
    return RestClient.builder()
        .requestFactory(requestFactory)
        .baseUrl(properties.baseUrl())
        .defaultHeader("X-Client-Id", properties.clientId())
        .defaultHeader("X-Api-Key", properties.apiKey())
        .defaultHeader("X-Tenant-Id", properties.tenantId())
        .defaultHeader(HttpHeaders.ACCEPT, "application/json")
        .build();
  }
}
