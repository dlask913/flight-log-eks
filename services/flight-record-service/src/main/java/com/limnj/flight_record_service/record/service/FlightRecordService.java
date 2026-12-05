package com.limnj.flight_record_service.record.service;

import com.limnj.flight_record_service.record.dto.FlightRecordRequestDto;
import com.limnj.flight_record_service.record.dto.FlightRecordResponseDto;
import com.limnj.flight_record_service.record.entity.FlightRecord;
import com.limnj.flight_record_service.record.repository.FlightRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service @Transactional
@RequiredArgsConstructor
public class FlightRecordService {
    private final FlightRecordRepository flightRecordRepository;

    /* 비행 기록 저장 */
    public FlightRecordResponseDto createFlightRecord(FlightRecordRequestDto requestDto){
        FlightRecord flightRecord = flightRecordRepository.save(FlightRecord.from(requestDto));
        return FlightRecordResponseDto.fromEntity(flightRecord);
    }

    /* 게스트의 모든 비행 기록 조회 */
    @Transactional(readOnly = true)
    public List<FlightRecordResponseDto> getFlightRecordsByGuestId(Long guestId){
        List<FlightRecord> flightRecords = flightRecordRepository.findByGuestIdOrderByFlightDateDescIdDesc(guestId);
        return flightRecords.stream()
                .map(FlightRecordResponseDto::fromEntity)
                .toList();
    }
}
