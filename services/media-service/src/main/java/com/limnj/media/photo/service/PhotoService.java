package com.limnj.media.photo.service;

import com.limnj.media.photo.dto.PhotoResponseDto;
import com.limnj.media.photo.dto.PhotoUploadRequestDto;
import com.limnj.media.photo.dto.StoredPhotoDto;
import com.limnj.media.photo.entity.Photo;
import com.limnj.media.photo.repository.PhotoRepository;
import com.limnj.media.storage.FileStorageService;
import com.limnj.media.photo.exception.InvalidUploadException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service @Transactional
@RequiredArgsConstructor
public class PhotoService {
    private final PhotoRepository photoRepository;
    private final FileStorageService fileStorageService;
    public List<PhotoResponseDto> createPhotos(PhotoUploadRequestDto requestDto, List<MultipartFile> imgFiles) {
        if (requestDto == null || requestDto.photos() == null || imgFiles == null
                || imgFiles.isEmpty() || imgFiles.size() > 3
                || requestDto.photos().size() != imgFiles.size()) {
            throw new InvalidUploadException("사진은 1~3장이어야 하며 메타데이터와 파일 개수가 같아야 합니다.");
        }

        List<Photo> photos = new ArrayList<>();
        for (int i = 0; i < imgFiles.size(); i++) {
            // todo: DB 저장이 실패하면, 먼저 저장한 파일은 삭제되지 않음
            StoredPhotoDto storedPhoto = fileStorageService.uploadFile(imgFiles.get(i));
            photos.add(Photo.from(requestDto.photos().get(i), storedPhoto));
        }

        return photoRepository.saveAll(photos).stream()
                .map(PhotoResponseDto::fromEntity)
                .toList();
    }
}
