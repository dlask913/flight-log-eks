package com.limnj.media.photo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PhotoUploadRequestDto(
        @NotNull @Size(min = 1, max = 3)
        List<@NotNull @Valid PhotoRequestDto> photos
) {
}
