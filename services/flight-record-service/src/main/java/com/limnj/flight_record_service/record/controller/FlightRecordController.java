package com.limnj.flight_record_service.record.controller;

import com.limnj.flight_record_service.record.dto.FlightRecordRequestDto;
import com.limnj.flight_record_service.record.dto.FlightRecordResponseDto;
import com.limnj.flight_record_service.record.service.FlightRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/flight-records")
public class FlightRecordController {
    private final FlightRecordService flightRecordService;

    @PostMapping({"", "/"})
    public ResponseEntity<FlightRecordResponseDto> createFlightRecordByGuest(@Valid @RequestBody FlightRecordRequestDto requestDto){
        // todo: guestId만으로 다른 게스트의 기록에 접근 가능
        FlightRecordResponseDto responseDto = flightRecordService.createFlightRecord(requestDto);
        return ResponseEntity.ok().body(responseDto);
    }

    @GetMapping("/{guestId}")
    public ResponseEntity<List<FlightRecordResponseDto>> getFlightRecordsByGuest(@PathVariable("guestId") Long guestId){
        // todo: 다른 게스트의 ID로 기록을 생성하거나 조회 가능 (인증 필요)
        List<FlightRecordResponseDto> responeList = flightRecordService.getFlightRecordsByGuestId(guestId);
        return ResponseEntity.ok().body(responeList);
    }

    @DeleteMapping("/{flightRecordId}")
    public ResponseEntity<Void> deleteFlightRecord(@PathVariable("flightRecordId") Long flightRecordId,
                                                   @RequestParam("guestId") Long guestId) {
        // todo: guestId는 클라이언트가 보내는 값이라 위조 가능 (인증 필요)
        flightRecordService.deleteFlightRecord(flightRecordId, guestId);
        return ResponseEntity.noContent().build();
    }
}
