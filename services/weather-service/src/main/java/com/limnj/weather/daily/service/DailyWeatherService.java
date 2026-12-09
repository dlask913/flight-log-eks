package com.limnj.weather.daily.service;

import com.limnj.weather.airport.AirportLocation;
import com.limnj.weather.airport.AirportRegistry;
import com.limnj.weather.daily.dto.DailyWeatherQueryDto;
import com.limnj.weather.daily.dto.DailyWeatherResponseDto;
import com.limnj.weather.openmeteo.OpenMeteoClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Service
@RequiredArgsConstructor
public class DailyWeatherService {
    private static final Logger log = LoggerFactory.getLogger(DailyWeatherService.class);
    private final AirportRegistry airportRegistry;
    private final OpenMeteoClient openMeteoClient;
    private final ExecutorService weatherLookupExecutor;

    public List<DailyWeatherResponseDto> getDailyWeathers(List<DailyWeatherQueryDto> queries) {
        List<CompletableFuture<DailyWeatherResponseDto>> futures = queries.stream()
                .distinct() // 값이 같은 조회는 한 번만
                .map(query -> CompletableFuture.supplyAsync(() -> lookup(query), weatherLookupExecutor))
                .toList();
        return futures.stream().map(CompletableFuture::join).toList();
    }

    private DailyWeatherResponseDto lookup(DailyWeatherQueryDto query) {
        return airportRegistry.find(query.getAirportCode())
                .map(location -> fetch(location, query))
                .orElseGet(() -> DailyWeatherResponseDto.unavailable(query));
    }

    // 외부 API가 실패해도 해당 항목만 날씨 없이 응답
    private DailyWeatherResponseDto fetch(AirportLocation location, DailyWeatherQueryDto query) {
        try {
            DailyWeatherResponseDto weather = openMeteoClient.fetchDaily(location, query.getDate());
            return weather != null ? weather : DailyWeatherResponseDto.unavailable(query);
        } catch (RestClientException e) {
            log.warn("날씨 조회에 실패했습니다: {} {}", query.getAirportCode(), query.getDate(), e);
            return DailyWeatherResponseDto.unavailable(query);
        }
    }
}
