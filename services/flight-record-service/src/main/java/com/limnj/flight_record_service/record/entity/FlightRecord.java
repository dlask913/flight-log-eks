package com.limnj.flight_record_service.record.entity;

import com.limnj.flight_record_service.record.dto.FlightRecordRequestDto;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity @Table(name = "flight_record") @Getter
public class FlightRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "flight_record_id")
    private Long id;
    private Long guestId;
    private String airlineCode;
    private String flightNumber;
    private String depAirportCode;
    private String arrAirportCode;
    private LocalDate flightDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private SeatClass seatClass;

    @Column(columnDefinition = "TEXT")
    private String comment;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static FlightRecord from(FlightRecordRequestDto requestDto){
        FlightRecord flightRecord = new FlightRecord();
        flightRecord.guestId = requestDto.getGuestId();
        flightRecord.airlineCode = requestDto.getAirlineCode();
        flightRecord.flightNumber = requestDto.getFlightNumber();
        flightRecord.depAirportCode = requestDto.getDepAirportCode();
        flightRecord.arrAirportCode = requestDto.getArrAirportCode();
        flightRecord.flightDate = requestDto.getFlightDate();
        flightRecord.seatClass = requestDto.getSeatClass();
        flightRecord.comment = requestDto.getComment();
        flightRecord.createdAt = LocalDateTime.now();
        flightRecord.updatedAt = LocalDateTime.now();
        return flightRecord;
    }
}
