package com.limnj.flight_record_service.exception;

import com.limnj.flight_record_service.guest.exception.DuplicateNicknameException;
import com.limnj.flight_record_service.guest.exception.GuestNotFoundException;
import com.limnj.flight_record_service.record.exception.FlightRecordNotFoundException;
import com.limnj.flight_record_service.record.exception.PhotoCleanupException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(FlightRecordNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleFlightRecordNotFound(FlightRecordNotFoundException exception) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ApiErrorResponse("FLIGHT_RECORD_NOT_FOUND", exception.getMessage()));
    }

    // media-service 호출 실패: 기록은 지우지 않고 다시 시도하도록 안내
    @ExceptionHandler(PhotoCleanupException.class)
    public ResponseEntity<ApiErrorResponse> handlePhotoCleanup(PhotoCleanupException exception) {
        log.warn("사진 정리에 실패해 기록을 삭제하지 않았습니다.", exception);
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiErrorResponse("PHOTO_CLEANUP_FAILED", exception.getMessage()));
    }

    @ExceptionHandler(DuplicateNicknameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateNickname(DuplicateNicknameException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ApiErrorResponse(
                        "DUPLICATE_NICKNAME", exception.getMessage()
                ));
    }

    @ExceptionHandler(GuestNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGuestNotFound(GuestNotFoundException exception) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ApiErrorResponse(
                        "GUEST_NOT_FOUND", exception.getMessage()
                ));
    }
}
