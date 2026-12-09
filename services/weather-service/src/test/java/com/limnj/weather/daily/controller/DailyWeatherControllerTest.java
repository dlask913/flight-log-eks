package com.limnj.weather.daily.controller;

import com.limnj.weather.daily.dto.DailyWeatherQueryDto;
import com.limnj.weather.daily.dto.DailyWeatherResponseDto;
import com.limnj.weather.daily.model.WeatherCondition;
import com.limnj.weather.daily.service.DailyWeatherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DailyWeatherController.class)
class DailyWeatherControllerTest {
    private static final String URL = "/api/weather/daily/search";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DailyWeatherService dailyWeatherService;

    @Test
    void returnsWeathers() throws Exception {
        DailyWeatherQueryDto query = new DailyWeatherQueryDto("NRT", LocalDate.of(2025, 5, 1));
        given(dailyWeatherService.getDailyWeathers(List.of(query))).willReturn(List.of(
                DailyWeatherResponseDto.of("NRT", LocalDate.of(2025, 5, 1), 22.1, 14.3, WeatherCondition.RAIN)));

        search("[{\"airportCode\":\"NRT\",\"date\":\"2025-05-01\"}]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].airportCode").value("NRT"))
                .andExpect(jsonPath("$[0].date").value("2025-05-01"))
                .andExpect(jsonPath("$[0].available").value(true))
                .andExpect(jsonPath("$[0].label").value("비"));
    }

    @Test
    void rejectsInvalidAirportCode() throws Exception {
        expectBadRequest(search("[{\"airportCode\":\"nrt\",\"date\":\"2025-05-01\"}]"),
                "airportCode는 대문자 3글자여야 합니다.");
    }

    @Test
    void rejectsMissingDate() throws Exception {
        expectBadRequest(search("[{\"airportCode\":\"NRT\"}]"), "date는 필수입니다.");
    }

    @Test
    void rejectsEmptyList() throws Exception {
        expectBadRequest(search("[]"), "조회할 항목이 없습니다.");
    }

    @Test
    void rejectsTooManyItems() throws Exception {
        String body = IntStream.range(0, 51)
                .mapToObj(i -> "{\"airportCode\":\"NRT\",\"date\":\"2025-05-01\"}")
                .collect(Collectors.joining(",", "[", "]"));
        expectBadRequest(search(body), "한 번에 최대 50건까지 조회할 수 있습니다.");
    }

    @Test
    void rejectsUnreadableBody() throws Exception {
        String message = "요청 본문은 [{\"airportCode\":\"NRT\",\"date\":\"2025-05-01\"}] 형식이어야 합니다.";
        expectBadRequest(search("[{\"airportCode\":\"NRT\",\"date\":\"2025-02-30\"}]"), message);
        expectBadRequest(search("not json"), message);
        expectBadRequest(mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)), message);
    }

    private ResultActions search(String body) throws Exception {
        return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void expectBadRequest(ResultActions result, String message) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_WEATHER_REQUEST"))
                .andExpect(jsonPath("$.message").value(message));
        verifyNoInteractions(dailyWeatherService);
    }
}
