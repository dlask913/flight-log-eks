package com.limnj.media.photo.controller;

import com.limnj.media.photo.dto.PhotoFileDto;
import com.limnj.media.photo.dto.PhotoUploadRequestDto;
import com.limnj.media.photo.dto.PhotoResponseDto;
import com.limnj.media.photo.service.PhotoService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/photo")
@RequiredArgsConstructor
public class PhotoController {
    // 파일 이름이 UUID라 내용이 바뀌지 않으므로 브라우저가 오래 캐시해도 됩니다.
    private static final CacheControl FILE_CACHE = CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();

    private final PhotoService photoService;

    @PostMapping(value = {"", "/"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<PhotoResponseDto>> createPhotos(
            @Valid @RequestPart("photoMetadata") PhotoUploadRequestDto requestDto,
            @RequestPart("imageFiles") List<MultipartFile> imageFiles) {
        List<PhotoResponseDto> responseDtoList = photoService.createPhotos(requestDto, imageFiles);
        return ResponseEntity.ok().body(responseDtoList);
    }

    @GetMapping({"", "/"})
    public ResponseEntity<List<PhotoResponseDto>> getPhotosByGuest(@RequestParam("guestId") Long guestId) {
        // todo: guestId만으로 다른 게스트의 사진 목록 조회 가능 (인증 필요)
        return ResponseEntity.ok().body(photoService.getPhotosByGuestId(guestId));
    }

    @GetMapping("/{photoId}/file")
    public ResponseEntity<Resource> getOriginal(@PathVariable("photoId") Long photoId) {
        return fileResponse(photoService.getPhotoFile(photoId, false));
    }

    @GetMapping("/{photoId}/thumbnail")
    public ResponseEntity<Resource> getThumbnail(@PathVariable("photoId") Long photoId) {
        return fileResponse(photoService.getPhotoFile(photoId, true));
    }

    private ResponseEntity<Resource> fileResponse(PhotoFileDto file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .cacheControl(FILE_CACHE)
                .body(new FileSystemResource(file.path()));
    }
}
