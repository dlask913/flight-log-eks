package com.limnj.flight_record_service.record.dto;

import com.limnj.flight_record_service.record.entity.SeatClass;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

import java.time.LocalDate;

@Getter
public class FlightRecordRequestDto {
    @NotNull
    private Long guestId;
    private String airlineCode;
    private String flightNumber;
    private String depAirportCode;
    private String arrAirportCode;
    private LocalDate flightDate;
    @NotNull
    private SeatClass seatClass;
    private String comment;
}
