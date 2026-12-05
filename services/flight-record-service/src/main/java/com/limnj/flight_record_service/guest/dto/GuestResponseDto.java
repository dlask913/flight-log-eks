package com.limnj.flight_record_service.guest.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter @NoArgsConstructor
public class GuestResponseDto {
    private Long guestId;
    private String nickname;

    @Builder
    public GuestResponseDto(Long guestId, String nickname) {
        this.guestId = guestId;
        this.nickname = nickname;
    }
}
