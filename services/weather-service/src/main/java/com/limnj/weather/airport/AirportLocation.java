package com.limnj.weather.airport;

// timezone은 Open-Meteo가 하루(00~24시) 경계를 정할 때 사용
public record AirportLocation(String code, double latitude, double longitude, String timezone) {
}
