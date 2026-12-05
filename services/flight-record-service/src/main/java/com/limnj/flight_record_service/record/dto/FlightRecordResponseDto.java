package com.limnj.flight_record_service.record.dto;


import com.limnj.flight_record_service.record.entity.FlightRecord;
import com.limnj.flight_record_service.record.entity.SeatClass;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter @NoArgsConstructor
public class FlightRecordResponseDto {
    private Long flightRecordId;
    private Long guestId;
    private String airlineCode;
    private String flightNumber;
    private String depAirportCode;
    private String arrAirportCode;
    private LocalDate flightDate;
    private SeatClass seatClass;
    private String comment;

    @Builder
    public FlightRecordResponseDto(Long flightRecordId, Long guestId, String airlineCode, String flightNumber, String depAirportCode, String arrAirportCode, LocalDate flightDate, SeatClass seatClass, String comment) {
        this.flightRecordId = flightRecordId;
        this.guestId = guestId;
        this.airlineCode = airlineCode;
        this.flightNumber = flightNumber;
        this.depAirportCode = depAirportCode;
        this.arrAirportCode = arrAirportCode;
        this.flightDate = flightDate;
        this.seatClass = seatClass;
        this.comment = comment;
    }

    public static FlightRecordResponseDto fromEntity(FlightRecord flightRecord){
        return FlightRecordResponseDto.builder()
                .flightRecordId(flightRecord.getId())
                .guestId(flightRecord.getGuestId())
                .airlineCode(flightRecord.getAirlineCode())
                .flightNumber(flightRecord.getFlightNumber())
                .depAirportCode(flightRecord.getDepAirportCode())
                .arrAirportCode(flightRecord.getArrAirportCode())
                .flightDate(flightRecord.getFlightDate())
                .seatClass(flightRecord.getSeatClass())
                .comment(flightRecord.getComment())
                .build();
    }
}
