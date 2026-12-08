package com.limnj.media.photo.exception;

public class PhotoNotFoundException extends RuntimeException {
    public PhotoNotFoundException() {
        super("사진을 찾을 수 없습니다.");
    }
}
