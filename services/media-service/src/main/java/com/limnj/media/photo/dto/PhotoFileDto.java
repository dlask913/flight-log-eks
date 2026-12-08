package com.limnj.media.photo.dto;

import java.nio.file.Path;

public record PhotoFileDto(
        Path path,
        String contentType
) {
}
