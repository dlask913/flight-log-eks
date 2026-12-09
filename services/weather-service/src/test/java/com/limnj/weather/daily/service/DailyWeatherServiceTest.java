package com.limnj.weather.daily.service;

import com.limnj.weather.airport.AirportRegistry;
import com.limnj.weather.daily.dto.DailyWeatherQueryDto;
import com.limnj.weather.daily.dto.DailyWeatherResponseDto;
import com.limnj.weather.daily.model.WeatherCondition;
import com.limnj.weather.openmeteo.OpenMeteoClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class DailyWeatherServiceTest {
    private static final LocalDate DATE = LocalDate.of(2025, 5, 1);

    private final OpenMeteoClient openMeteoClient = mock(OpenMeteoClient.class);
    private ExecutorService executor;
    private DailyWeatherService service;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(2);
        service = new DailyWeatherService(new AirportRegistry(), openMeteoClient, executor);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void fetchesDuplicateQueriesOnce() {
        given(openMeteoClient.fetchDaily(any(), eq(DATE)))
                .willReturn(DailyWeatherResponseDto.of("NRT", DATE, 22.1, 14.3, WeatherCondition.RAIN));

        List<DailyWeatherResponseDto> result = service.getDailyWeathers(List.of(
                new DailyWeatherQueryDto("NRT", DATE),
                new DailyWeatherQueryDto("NRT", DATE)));

        assertEquals(1, result.size());
        verify(openMeteoClient, times(1)).fetchDaily(any(), eq(DATE));
    }

    @Test
    void returnsUnavailableForUnknownAirportWithoutCallingApi() {
        List<DailyWeatherResponseDto> result = service.getDailyWeathers(List.of(new DailyWeatherQueryDto("XXX", DATE)));

        assertEquals(1, result.size());
        assertFalse(result.get(0).isAvailable());
        assertEquals("XXX", result.get(0).getAirportCode());
        verifyNoInteractions(openMeteoClient);
    }
}
