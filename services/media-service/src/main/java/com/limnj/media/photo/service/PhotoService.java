package com.limnj.media.photo.service;

import com.limnj.media.photo.dto.PhotoFileDto;
import com.limnj.media.photo.dto.PhotoResponseDto;
import com.limnj.media.photo.dto.PhotoUploadRequestDto;
import com.limnj.media.photo.dto.StoredPhotoDto;
import com.limnj.media.photo.entity.Photo;
import com.limnj.media.photo.repository.PhotoRepository;
import com.limnj.media.storage.FileStorageService;
import com.limnj.media.photo.exception.InvalidUploadException;
import com.limnj.media.photo.exception.PhotoNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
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

    /* 게스트의 모든 사진 조회 (비행 기록, 순서별 정렬) */
    @Transactional(readOnly = true)
    public List<PhotoResponseDto> getPhotosByGuestId(Long guestId) {
        return photoRepository.findByGuestIdOrderByFlightRecordIdAscSortOrderAsc(guestId).stream()
                .map(PhotoResponseDto::fromEntity)
                .toList();
    }

    /* 원본 또는 썸네일 파일 조회 */
    @Transactional(readOnly = true)
    public PhotoFileDto getPhotoFile(Long photoId, boolean thumbnail) {
        Photo photo = photoRepository.findById(photoId).orElseThrow(PhotoNotFoundException::new);
        Path path = fileStorageService.findFile(thumbnail ? photo.getThumbnailPath() : photo.getOriginPath());
        if (path == null) {
            throw new PhotoNotFoundException();
        }
        return new PhotoFileDto(path, photo.getContentType());
    }
}
