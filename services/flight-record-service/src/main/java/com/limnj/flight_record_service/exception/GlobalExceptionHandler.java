package com.limnj.flight_record_service.exception;

import com.limnj.flight_record_service.guest.exception.DuplicateNicknameException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(DuplicateNicknameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateNickname(DuplicateNicknameException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ApiErrorResponse(
                        "DUPLICATE_NICKNAME", exception.getMessage()
                ));
    }
}
