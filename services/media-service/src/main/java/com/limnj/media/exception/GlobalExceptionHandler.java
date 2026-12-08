package com.limnj.media.exception;

import com.limnj.media.photo.exception.InvalidUploadException;
import com.limnj.media.photo.exception.PhotoNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidUploadException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidUpload(InvalidUploadException exception) {
        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse("INVALID_UPLOAD", exception.getMessage()));
    }

    @ExceptionHandler(PhotoNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handlePhotoNotFound(PhotoNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiErrorResponse("PHOTO_NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ApiErrorResponse> handleStorageFailure(StorageException exception) {
        log.error("사진 파일 저장 또는 정리에 실패했습니다.", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiErrorResponse("STORAGE_ERROR", "사진 파일 처리에 실패했습니다."));
    }

    public record ApiErrorResponse(String code, String message) {
    }
}
