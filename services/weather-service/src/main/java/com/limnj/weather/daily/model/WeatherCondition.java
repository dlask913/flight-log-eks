package com.limnj.weather.daily.model;

// 화면에 보여줄 날씨 분류
public enum WeatherCondition {
    CLEAR("맑음"),
    PARTLY_CLOUDY("구름 조금"),
    CLOUDY("흐림"),
    FOG("안개"),
    DRIZZLE("이슬비"),
    RAIN("비"),
    SNOW("눈"),
    THUNDERSTORM("뇌우");

    private final String label;

    WeatherCondition(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
