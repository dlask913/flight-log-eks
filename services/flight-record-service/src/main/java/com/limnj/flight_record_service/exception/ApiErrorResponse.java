package com.limnj.flight_record_service.exception;

public record ApiErrorResponse(
        String code,
        String message
) {
}