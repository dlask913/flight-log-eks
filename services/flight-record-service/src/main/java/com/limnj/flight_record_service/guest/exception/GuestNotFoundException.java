package com.limnj.flight_record_service.guest.exception;

public class GuestNotFoundException extends RuntimeException {

    public GuestNotFoundException() {
        super("닉네임에 해당하는 게스트가 없습니다.");
    }
}
