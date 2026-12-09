package com.limnj.media.photo.controller;

import com.limnj.media.photo.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 클러스터 안의 다른 서비스만 호출하는 API. Ingress에 /internal 경로가 없어 외부에서는 접근할 수 없습니다.
@RestController
@RequestMapping("/internal/photos")
@RequiredArgsConstructor
public class InternalPhotoController {
    private final PhotoService photoService;

    @DeleteMapping({"", "/"})
    public ResponseEntity<Void> deletePhotosOfRecord(@RequestParam("flightRecordId") Long flightRecordId,
                                                     @RequestParam("guestId") Long guestId) {
        photoService.deletePhotosOfRecord(flightRecordId, guestId);
        return ResponseEntity.noContent().build();
    }
}
