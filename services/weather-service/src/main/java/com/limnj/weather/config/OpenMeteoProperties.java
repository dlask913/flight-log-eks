package com.limnj.weather.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("weather.open-meteo")
public record OpenMeteoProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
