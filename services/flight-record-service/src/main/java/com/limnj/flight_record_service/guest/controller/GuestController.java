package com.limnj.flight_record_service.guest.controller;

import com.limnj.flight_record_service.guest.dto.GuestRequestDto;
import com.limnj.flight_record_service.guest.dto.GuestResponseDto;
import com.limnj.flight_record_service.guest.service.GuestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/guest")
@RequiredArgsConstructor
public class GuestController {
    private final GuestService guestService;

    @PostMapping({"", "/"})
    public ResponseEntity<?> createGuest(@Valid @RequestBody GuestRequestDto requestDto){
        GuestResponseDto responseDto = guestService.createGuest(requestDto);
        return ResponseEntity.ok().body(responseDto);
    }

    @GetMapping
    public ResponseEntity<GuestResponseDto> getGuest(@RequestParam("nickname") String nickname){
        // todo: 닉네임만 알면 다른 게스트로 접속 가능 (인증 필요)
        GuestResponseDto responseDto = guestService.getGuestByNickname(nickname);
        return ResponseEntity.ok().body(responseDto);
    }
}
