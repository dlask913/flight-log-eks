package com.limnj.flight_record_service.record.exception;

public class PhotoCleanupException extends RuntimeException {

    public PhotoCleanupException(Throwable cause) {
        super("사진을 정리하지 못해 기록을 삭제하지 못했습니다.", cause);
    }
}
