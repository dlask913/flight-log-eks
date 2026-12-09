package com.limnj.flight_record_service.record.service;

import com.limnj.flight_record_service.record.client.MediaPhotoClient;
import com.limnj.flight_record_service.record.dto.FlightRecordRequestDto;
import com.limnj.flight_record_service.record.dto.FlightRecordResponseDto;
import com.limnj.flight_record_service.record.entity.FlightRecord;
import com.limnj.flight_record_service.record.exception.FlightRecordNotFoundException;
import com.limnj.flight_record_service.record.repository.FlightRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service @Transactional
@RequiredArgsConstructor
public class FlightRecordService {
    private final FlightRecordRepository flightRecordRepository;
    private final MediaPhotoClient mediaPhotoClient;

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

    /* 비행 기록 삭제: 사진을 먼저 지우고, 성공하면 기록을 지웁니다. */
    public void deleteFlightRecord(Long flightRecordId, Long guestId) {
        FlightRecord flightRecord = flightRecordRepository.findById(flightRecordId)
                .filter(record -> record.getGuestId().equals(guestId)) // 다른 게스트의 기록도 '없음'으로 응답
                .orElseThrow(FlightRecordNotFoundException::new);
        mediaPhotoClient.deletePhotosOfRecord(flightRecordId, guestId);
        flightRecordRepository.delete(flightRecord);
    }
}
