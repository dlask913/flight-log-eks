package com.limnj.media.photo.dto;

public record StoredPhotoDto(
        String originalName,
        String originalPath,
        String thumbnailPath,
        String contentType,
        long fileSize
) {
}
