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
    private String thumbnailPath;
    private String contentType;
    private int sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Builder
    public PhotoResponseDto(Long photoId, Long flightRecordId, Long guestId, String thumbnailPath, String contentType, int sortOrder, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.photoId = photoId;
        this.flightRecordId = flightRecordId;
        this.guestId = guestId;
        this.thumbnailPath = thumbnailPath;
        this.contentType = contentType;
        this.sortOrder = sortOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static PhotoResponseDto fromEntity(Photo photo){
        return PhotoResponseDto.builder()
                .photoId(photo.getId())
                .flightRecordId(photo.getFlightRecordId())
                .guestId(photo.getGuestId())
                .thumbnailPath(photo.getThumbnailPath())
                .contentType(photo.getContentType())
                .sortOrder(photo.getSortOrder())
                .createdAt(photo.getCreatedAt())
                .updatedAt(photo.getUpdatedAt())
                .build();
    }
}
