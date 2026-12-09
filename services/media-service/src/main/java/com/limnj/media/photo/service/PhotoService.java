package com.limnj.media.photo.service;

import com.limnj.media.exception.StorageException;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service @Transactional
@RequiredArgsConstructor
public class PhotoService {
    private static final Logger log = LoggerFactory.getLogger(PhotoService.class);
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

    /* 비행 기록에 연결된 사진 삭제. 사진이 없어도 성공으로 처리합니다. */
    public void deletePhotosOfRecord(Long flightRecordId, Long guestId) {
        List<Photo> photos = photoRepository.findByFlightRecordIdAndGuestId(flightRecordId, guestId);
        if (photos.isEmpty()) {
            return;
        }
        photoRepository.deleteAll(photos);
        photoRepository.flush(); // DB 삭제가 실패하면 파일은 지우지 않도록 먼저 반영
        photos.stream()
                .flatMap(photo -> Stream.of(photo.getOriginPath(), photo.getThumbnailPath()))
                .filter(Objects::nonNull)
                .forEach(this::deleteFileQuietly);
    }

    // 파일 삭제 실패는 화면에 영향이 없어 로그만 남깁니다. (EFS에 파일이 남을 수 있음)
    private void deleteFileQuietly(String relativePath) {
        try {
            fileStorageService.deleteFile(relativePath);
        } catch (StorageException e) {
            log.warn("사진 파일을 지우지 못했습니다: {}", relativePath, e);
        }
    }
}
