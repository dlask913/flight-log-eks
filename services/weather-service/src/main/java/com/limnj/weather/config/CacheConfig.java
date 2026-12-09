package com.limnj.weather.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

// 캐시 이름과 크기·만료 시간은 application.yaml의 spring.cache.* 에서 설정합니다.
@Configuration
@EnableCaching
public class CacheConfig {
}
