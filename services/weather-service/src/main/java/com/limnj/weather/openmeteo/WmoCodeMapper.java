package com.limnj.weather.openmeteo;

import com.limnj.weather.daily.model.WeatherCondition;

public final class WmoCodeMapper {
    private WmoCodeMapper() {
    }

    // Open-Meteo 문서의 WMO 코드 표를 화면에 보여줄 분류로 묶는다.
    public static WeatherCondition toCondition(Integer code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case 0, 1 -> WeatherCondition.CLEAR;
            case 2 -> WeatherCondition.PARTLY_CLOUDY;
            case 3 -> WeatherCondition.CLOUDY;
            case 45, 48 -> WeatherCondition.FOG;
            case 51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE;
            case 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN;
            case 71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW;
            case 95, 96, 97, 99 -> WeatherCondition.THUNDERSTORM;
            default -> null;
        };
    }
}
