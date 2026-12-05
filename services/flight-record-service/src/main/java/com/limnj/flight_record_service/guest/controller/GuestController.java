package com.limnj.flight_record_service.guest.controller;

import com.limnj.flight_record_service.guest.dto.GuestRequestDto;
import com.limnj.flight_record_service.guest.dto.GuestResponseDto;
import com.limnj.flight_record_service.guest.service.GuestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/guest")
@RequiredArgsConstructor
public class GuestController {
    private final GuestService guestService;

    @PostMapping("/")
    public ResponseEntity<?> createGuest(@Valid @RequestBody GuestRequestDto requestDto){
        GuestResponseDto responseDto = guestService.createGuest(requestDto);
        return ResponseEntity.ok().body(responseDto);
    }
}
