package com.limnj.media.photo.dto;

import com.limnj.media.photo.entity.Photo;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter @NoArgsConstructor
public class PhotoResponseDto {
    private Long photoId;
    private Long flightRecordId;
    private Long guestId;
    private String imageUrl; // 원본 이미지 URL
    private String thumbnailUrl; // 썸네일 URL, 썸네일이 없으면 null
    private String contentType;
    private int sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Builder
    public PhotoResponseDto(Long photoId, Long flightRecordId, Long guestId, String imageUrl, String thumbnailUrl, String contentType, int sortOrder, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.photoId = photoId;
        this.flightRecordId = flightRecordId;
        this.guestId = guestId;
        this.imageUrl = imageUrl;
        this.thumbnailUrl = thumbnailUrl;
        this.contentType = contentType;
        this.sortOrder = sortOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // 서버 내부 저장 경로 대신 파일을 내려주는 API 경로를 응답합니다.
    public static PhotoResponseDto fromEntity(Photo photo){
        String baseUrl = "/api/photo/" + photo.getId();
        return PhotoResponseDto.builder()
                .photoId(photo.getId())
                .flightRecordId(photo.getFlightRecordId())
                .guestId(photo.getGuestId())
                .imageUrl(baseUrl + "/file")
                .thumbnailUrl(photo.getThumbnailPath() == null ? null : baseUrl + "/thumbnail")
                .contentType(photo.getContentType())
                .sortOrder(photo.getSortOrder())
                .createdAt(photo.getCreatedAt())
                .updatedAt(photo.getUpdatedAt())
                .build();
    }
}
