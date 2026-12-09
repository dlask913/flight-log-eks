package com.limnj.weather.openmeteo;

import com.limnj.weather.airport.AirportLocation;
import com.limnj.weather.daily.dto.DailyWeatherResponseDto;
import com.limnj.weather.daily.model.WeatherCondition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenMeteoClientTest {
    private static final AirportLocation NRT = new AirportLocation("NRT", 35.772, 140.3929, "Asia/Tokyo");
    private static final LocalDate DATE = LocalDate.of(2025, 5, 1);

    private MockRestServiceServer server;
    private OpenMeteoClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://archive-api.open-meteo.com");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new OpenMeteoClient(builder.build());
    }

    @Test
    void requestsDailyArchiveAndMapsResponse() {
        server.expect(requestTo(startsWith("https://archive-api.open-meteo.com/v1/archive")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("start_date", "2025-05-01"))
                .andExpect(queryParam("end_date", "2025-05-01"))
                .andExpect(queryParam("daily", "temperature_2m_max,temperature_2m_min,weather_code"))
                .andExpect(queryParam("timezone", "Asia/Tokyo"))
                .andRespond(withSuccess("""
                        {"latitude":35.75,"longitude":140.375,"timezone":"Asia/Tokyo",
                         "daily_units":{"time":"iso8601","temperature_2m_max":"°C"},
                         "daily":{"time":["2025-05-01"],"temperature_2m_max":[22.1],
                                  "temperature_2m_min":[14.3],"weather_code":[61]}}
                        """, MediaType.APPLICATION_JSON));

        DailyWeatherResponseDto weather = client.fetchDaily(NRT, DATE);

        server.verify();
        assertTrue(weather.isAvailable());
        assertEquals("NRT", weather.getAirportCode());
        assertEquals(DATE, weather.getDate());
        assertEquals(22.1, weather.getTemperatureMax());
        assertEquals(14.3, weather.getTemperatureMin());
        assertEquals(WeatherCondition.RAIN, weather.getCondition());
        assertEquals("비", weather.getLabel());
    }

    @Test
    void returnsNullWhenDataIsNotAvailableYet() {
        server.expect(requestTo(startsWith("https://archive-api.open-meteo.com/v1/archive")))
                .andRespond(withSuccess("""
                        {"daily":{"time":["2025-05-01"],"temperature_2m_max":[null],
                                  "temperature_2m_min":[null],"weather_code":[null]}}
                        """, MediaType.APPLICATION_JSON));

        assertNull(client.fetchDaily(NRT, DATE));
    }
}
