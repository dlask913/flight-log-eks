package com.limnj.weather.openmeteo;

import com.limnj.weather.daily.model.WeatherCondition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WmoCodeMapperTest {

    @Test
    void mapsWmoCodesToConditions() {
        assertEquals(WeatherCondition.CLEAR, WmoCodeMapper.toCondition(0));
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WmoCodeMapper.toCondition(2));
        assertEquals(WeatherCondition.CLOUDY, WmoCodeMapper.toCondition(3));
        assertEquals(WeatherCondition.RAIN, WmoCodeMapper.toCondition(61));
        assertEquals(WeatherCondition.RAIN, WmoCodeMapper.toCondition(81));
        assertEquals(WeatherCondition.SNOW, WmoCodeMapper.toCondition(71));
        assertEquals(WeatherCondition.THUNDERSTORM, WmoCodeMapper.toCondition(95));
    }

    @Test
    void returnsNullForMissingOrUnknownCode() {
        assertNull(WmoCodeMapper.toCondition(null));
        assertNull(WmoCodeMapper.toCondition(42));
    }
}
