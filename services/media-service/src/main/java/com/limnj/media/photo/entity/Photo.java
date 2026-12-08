package com.limnj.media.photo.entity;

import com.limnj.media.photo.dto.PhotoRequestDto;
import com.limnj.media.photo.dto.StoredPhotoDto;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity @Table(name = "photo")
@Getter
public class Photo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "photo_id")
    private Long id;
    private Long flightRecordId;
    private Long guestId;
    private String originName;
    private String originPath;
    private String thumbnailPath;
    private String contentType;
    private Long fileSize;
    private String status;
    private int sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static Photo from(PhotoRequestDto requestDto, StoredPhotoDto storedPhotoDto) {
        Photo photo = new Photo();
        photo.flightRecordId = requestDto.getFlightRecordId();
        photo.guestId = requestDto.getGuestId();
        photo.originName = storedPhotoDto.originalName();
        photo.originPath = storedPhotoDto.originalPath();
        photo.thumbnailPath = storedPhotoDto.thumbnailPath();
        photo.contentType = storedPhotoDto.contentType();
        photo.fileSize = storedPhotoDto.fileSize();
        photo.status = "READY";
        photo.sortOrder = requestDto.getSortOrder();
        photo.createdAt = LocalDateTime.now();
        photo.updatedAt = LocalDateTime.now();
        return photo;
    }

}
