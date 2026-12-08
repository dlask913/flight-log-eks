package com.limnj.flight_record_service.guest.service;

import com.limnj.flight_record_service.guest.dto.GuestRequestDto;
import com.limnj.flight_record_service.guest.dto.GuestResponseDto;
import com.limnj.flight_record_service.guest.entity.Guest;
import com.limnj.flight_record_service.guest.exception.DuplicateNicknameException;
import com.limnj.flight_record_service.guest.exception.GuestNotFoundException;
import com.limnj.flight_record_service.guest.repository.GuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
@RequiredArgsConstructor
public class GuestService {
    private final GuestRepository guestRepository;

    /* unique 한 게스트 생성 */
    public GuestResponseDto createGuest(GuestRequestDto requestDto){
        if (guestRepository.existsByNickname(requestDto.getNickname())) {
            throw new DuplicateNicknameException();
        }

        Guest guest = guestRepository.save(Guest.from(requestDto));
        return GuestResponseDto.builder()
                .guestId(guest.getId())
                .nickname(guest.getNickname())
                .build();
    }

    /* 닉네임으로 기존 게스트 조회 */
    @Transactional(readOnly = true)
    public GuestResponseDto getGuestByNickname(String nickname) {
        Guest guest = guestRepository.findByNickname(nickname)
                .orElseThrow(GuestNotFoundException::new);
        return GuestResponseDto.builder()
                .guestId(guest.getId())
                .nickname(guest.getNickname())
                .build();
    }
}
