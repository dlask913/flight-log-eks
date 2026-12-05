package com.limnj.flight_record_service.guest.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;

@Getter
public class GuestRequestDto {
    @NotNull
    private String nickname;
}
