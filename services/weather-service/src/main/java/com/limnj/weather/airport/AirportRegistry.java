package com.limnj.weather.airport;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// 프론트엔드 공항 목록(flight-catalog.js)과 같은 공항의 좌표·시간대입니다. 공항을 추가하면 함께 추가합니다.
@Component
public class AirportRegistry {
    private static final Map<String, AirportLocation> AIRPORTS = Stream.of(
            new AirportLocation("ICN", 37.4602, 126.4407, "Asia/Seoul"),
            new AirportLocation("GMP", 37.5583, 126.7906, "Asia/Seoul"),
            new AirportLocation("CJU", 33.5113, 126.4930, "Asia/Seoul"),
            new AirportLocation("PUS", 35.1795, 128.9382, "Asia/Seoul"),
            new AirportLocation("NRT", 35.7720, 140.3929, "Asia/Tokyo"),
            new AirportLocation("HND", 35.5494, 139.7798, "Asia/Tokyo"),
            new AirportLocation("KIX", 34.4320, 135.2304, "Asia/Tokyo"),
            new AirportLocation("FUK", 33.5859, 130.4511, "Asia/Tokyo"),
            new AirportLocation("TPE", 25.0797, 121.2342, "Asia/Taipei"),
            new AirportLocation("SIN", 1.3644, 103.9915, "Asia/Singapore"),
            new AirportLocation("BKK", 13.6900, 100.7501, "Asia/Bangkok"),
            new AirportLocation("CDG", 49.0097, 2.5479, "Europe/Paris"),
            new AirportLocation("LHR", 51.4700, -0.4543, "Europe/London"),
            new AirportLocation("JFK", 40.6413, -73.7781, "America/New_York"),
            new AirportLocation("LAX", 33.9416, -118.4085, "America/Los_Angeles")
    ).collect(Collectors.toUnmodifiableMap(AirportLocation::code, Function.identity()));

    public Optional<AirportLocation> find(String code) {
        return Optional.ofNullable(AIRPORTS.get(code));
    }
}
