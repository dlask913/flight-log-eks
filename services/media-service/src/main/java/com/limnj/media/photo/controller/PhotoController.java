package com.limnj.media.photo.controller;

import com.limnj.media.photo.dto.PhotoUploadRequestDto;
import com.limnj.media.photo.dto.PhotoResponseDto;
import com.limnj.media.photo.service.PhotoService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/photo")
@RequiredArgsConstructor
public class PhotoController {
    private final PhotoService photoService;

    @PostMapping(value = {"", "/"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<PhotoResponseDto>> createPhotos(
            @Valid @RequestPart("photoMetadata") PhotoUploadRequestDto requestDto,
            @RequestPart("imageFiles") List<MultipartFile> imageFiles) {
        List<PhotoResponseDto> responseDtoList = photoService.createPhotos(requestDto, imageFiles);
        return ResponseEntity.ok().body(responseDtoList);
    }
}
