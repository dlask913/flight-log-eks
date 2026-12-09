package com.limnj.flight_record_service.record.exception;

public class FlightRecordNotFoundException extends RuntimeException {

    public FlightRecordNotFoundException() {
        super("비행 기록을 찾을 수 없습니다.");
    }
}
