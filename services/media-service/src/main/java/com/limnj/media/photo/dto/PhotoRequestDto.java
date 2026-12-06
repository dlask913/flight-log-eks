package com.limnj.media.photo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;

@Getter
public class PhotoRequestDto {
    private Long flightRecordId;
    @NotNull
    private Long guestId;
    @NotNull
    private Integer sortOrder;
}
