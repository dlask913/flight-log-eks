package com.limnj.weather.daily.dto;

import com.limnj.weather.daily.model.WeatherCondition;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter @NoArgsConstructor
public class DailyWeatherResponseDto {
    private String airportCode;
    private LocalDate date;
    private boolean available;
    private Double temperatureMax;
    private Double temperatureMin;
    private WeatherCondition condition;
    private String label;

    @Builder
    public DailyWeatherResponseDto(String airportCode, LocalDate date, boolean available, Double temperatureMax,
                                   Double temperatureMin, WeatherCondition condition, String label) {
        this.airportCode = airportCode;
        this.date = date;
        this.available = available;
        this.temperatureMax = temperatureMax;
        this.temperatureMin = temperatureMin;
        this.condition = condition;
        this.label = label;
    }

    public static DailyWeatherResponseDto of(String airportCode, LocalDate date, double temperatureMax,
                                             double temperatureMin, WeatherCondition condition) {
        return DailyWeatherResponseDto.builder()
                .airportCode(airportCode)
                .date(date)
                .available(true)
                .temperatureMax(temperatureMax)
                .temperatureMin(temperatureMin)
                .condition(condition)
                .label(condition == null ? null : condition.label())
                .build();
    }

    public static DailyWeatherResponseDto unavailable(DailyWeatherQueryDto query) {
        return DailyWeatherResponseDto.builder()
                .airportCode(query.getAirportCode())
                .date(query.getDate())
                .available(false)
                .build();
    }
}
