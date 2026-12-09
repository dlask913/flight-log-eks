package com.limnj.weather.openmeteo;

import com.limnj.weather.airport.AirportLocation;
import com.limnj.weather.daily.dto.DailyWeatherResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OpenMeteoClient {
    private static final String DAILY_VARIABLES = "temperature_2m_max,temperature_2m_min,weather_code";
    private final RestClient openMeteoRestClient;

    // 데이터가 아직 없으면 null을 반환하고 캐시하지 않습니다. 실패는 예외로 전달해 역시 캐시하지 않습니다.
    // 캐시 키는 파라미터 전체(location, date)입니다. 파라미터 이름을 쓰지 않아 빌드 방식과 상관없이 동작합니다.
    @Cacheable(cacheNames = "dailyWeather", unless = "#result == null")
    public DailyWeatherResponseDto fetchDaily(AirportLocation location, LocalDate date) {
        OpenMeteoResponseDto response = openMeteoRestClient.get()
                .uri(uri -> uri.path("/v1/archive")
                        .queryParam("latitude", location.latitude())
                        .queryParam("longitude", location.longitude())
                        .queryParam("start_date", date)
                        .queryParam("end_date", date)
                        .queryParam("daily", DAILY_VARIABLES)
                        .queryParam("timezone", location.timezone())
                        .build())
                .retrieve()
                .body(OpenMeteoResponseDto.class);
        return toDailyWeather(response, location.code(), date);
    }

    private DailyWeatherResponseDto toDailyWeather(OpenMeteoResponseDto response, String airportCode, LocalDate date) {
        if (response == null || response.getDaily() == null) {
            return null;
        }
        Double max = first(response.getDaily().getTemperatureMax());
        Double min = first(response.getDaily().getTemperatureMin());
        if (max == null || min == null) {
            return null;
        }
        Integer code = first(response.getDaily().getWeatherCode());
        return DailyWeatherResponseDto.of(airportCode, date, max, min, WmoCodeMapper.toCondition(code));
    }

    private static <T> T first(List<T> values) {
        return values == null || values.isEmpty() ? null : values.get(0);
    }
}
