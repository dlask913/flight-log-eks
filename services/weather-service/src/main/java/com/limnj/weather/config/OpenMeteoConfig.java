package com.limnj.weather.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
@EnableConfigurationProperties(OpenMeteoProperties.class)
public class OpenMeteoConfig {

    @Bean
    RestClient openMeteoRestClient(RestClient.Builder builder, OpenMeteoProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return builder.baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
    }

    // 여러 항목을 동시에 조회합니다. 외부 API 호출 한도를 고려해 작게 유지합니다.
    @Bean(destroyMethod = "shutdown")
    ExecutorService weatherLookupExecutor() {
        return Executors.newFixedThreadPool(4);
    }
}
