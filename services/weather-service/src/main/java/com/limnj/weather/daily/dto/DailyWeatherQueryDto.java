package com.limnj.weather.daily.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor  // JSON 역직렬화용
@AllArgsConstructor // 테스트에서 직접 생성
@EqualsAndHashCode  // 값이 같으면 같은 조회
public class DailyWeatherQueryDto {
    @NotNull(message = "airportCode는 필수입니다.")
    @Pattern(regexp = "[A-Z]{3}", message = "airportCode는 대문자 3글자여야 합니다.")
    private String airportCode;

    @NotNull(message = "date는 필수입니다.")
    private LocalDate date;
}
