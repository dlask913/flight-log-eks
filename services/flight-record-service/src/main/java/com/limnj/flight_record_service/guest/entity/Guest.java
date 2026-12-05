package com.limnj.flight_record_service.guest.entity;

import com.limnj.flight_record_service.guest.dto.GuestRequestDto;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity @Table(name = "guest") @Getter
public class Guest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "guest_id")
    private Long id;
    @Column(unique = true)
    private String nickname;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static Guest from(GuestRequestDto requestDto){
        Guest guest = new Guest();
        guest.nickname = requestDto.getNickname();
        guest.createdAt = LocalDateTime.now();
        guest.updatedAt = LocalDateTime.now();
        return guest;
    }
}
