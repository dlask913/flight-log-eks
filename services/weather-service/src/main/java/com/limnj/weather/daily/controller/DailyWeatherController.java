package com.limnj.weather.daily.controller;

import com.limnj.weather.daily.dto.DailyWeatherQueryDto;
import com.limnj.weather.daily.dto.DailyWeatherResponseDto;
import com.limnj.weather.daily.service.DailyWeatherService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/weather/daily")
@RequiredArgsConstructor
public class DailyWeatherController {
    private final DailyWeatherService dailyWeatherService;

    // 예: POST /api/weather/daily/search  [{"airportCode":"NRT","date":"2025-05-01"}]
    @PostMapping("/search")
    public ResponseEntity<List<DailyWeatherResponseDto>> searchDailyWeathers(
            @RequestBody
            @NotEmpty(message = "조회할 항목이 없습니다.")
            @Size(max = 50, message = "한 번에 최대 50건까지 조회할 수 있습니다.")
            List<@Valid DailyWeatherQueryDto> queries) {
        return ResponseEntity.ok(dailyWeatherService.getDailyWeathers(queries));
    }
}
