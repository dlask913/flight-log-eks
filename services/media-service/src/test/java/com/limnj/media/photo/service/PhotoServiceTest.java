package com.limnj.media.photo.service;

import com.limnj.media.exception.StorageException;
import com.limnj.media.photo.dto.PhotoRequestDto;
import com.limnj.media.photo.dto.PhotoUploadRequestDto;
import com.limnj.media.photo.dto.StoredPhotoDto;
import com.limnj.media.photo.entity.Photo;
import com.limnj.media.photo.exception.InvalidUploadException;
import com.limnj.media.photo.repository.PhotoRepository;
import com.limnj.media.storage.FileStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PhotoServiceTest {
    private final PhotoRepository repository = mock(PhotoRepository.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final PhotoService service = new PhotoService(repository, storage);

    @Test
    void pairsEachMetadataEntryWithCorrespondingStoredFile() {
        var first = new MockMultipartFile("imageFiles", new byte[]{1});
        var second = new MockMultipartFile("imageFiles", new byte[]{2});
        when(storage.uploadFile(first)).thenReturn(new StoredPhotoDto(
                "one.png", "originals/one.png", null, "image/png", 100));
        when(storage.uploadFile(second)).thenReturn(new StoredPhotoDto(
                "two.jpg", "originals/two.jpg", null, "image/jpeg", 200));
        when(repository.saveAll(any())).thenAnswer(invocation -> {
            List<Photo> photos = invocation.getArgument(0);
            assertEquals(2, photos.size());
            assertEquals(10L, photos.get(0).getFlightRecordId());
            assertEquals("originals/one.png", photos.get(0).getOriginPath());
            assertEquals(100L, photos.get(0).getFileSize());
            assertNull(photos.get(1).getFlightRecordId());
            assertEquals("originals/two.jpg", photos.get(1).getOriginPath());
            assertEquals(200L, photos.get(1).getFileSize());
            ReflectionTestUtils.setField(photos.get(0), "id", 11L);
            ReflectionTestUtils.setField(photos.get(1), "id", 12L);
            return photos;
        });

        var response = service.createPhotos(new PhotoUploadRequestDto(List.of(
                metadata(10L, 3), metadata(null, 4))), List.of(first, second));

        assertEquals(11L, response.get(0).getPhotoId());
        assertEquals(3, response.get(0).getSortOrder());
        assertEquals("image/png", response.get(0).getContentType());
        assertEquals(12L, response.get(1).getPhotoId());
        assertEquals(4, response.get(1).getSortOrder());
        assertEquals("image/jpeg", response.get(1).getContentType());
    }

    @Test
    void rejectsMismatchedCountsBeforeWritingFiles() {
        var request = new PhotoUploadRequestDto(List.of(metadata(10L, 0)));
        var file = new MockMultipartFile("imageFiles", new byte[]{1});
        assertThrows(InvalidUploadException.class,
                () -> service.createPhotos(request, List.of(file, file)));
        verifyNoInteractions(storage, repository);
    }

    @Test
    void rejectsNullMetadataListBeforeWritingFiles() {
        assertThrows(InvalidUploadException.class, () -> service.createPhotos(
                new PhotoUploadRequestDto(null), List.of(new MockMultipartFile("imageFiles", new byte[]{1}))));
        verifyNoInteractions(storage, repository);
    }

    @Test
    void deletesPhotoRowsAndTheirFilesOfRecord() {
        var withThumbnail = Photo.from(metadata(10L, 0), new StoredPhotoDto(
                "one.png", "originals/one.png", "thumbnails/one.png", "image/png", 100));
        var withoutThumbnail = Photo.from(metadata(10L, 1), new StoredPhotoDto(
                "two.jpg", "originals/two.jpg", null, "image/jpeg", 200));
        var photos = List.of(withThumbnail, withoutThumbnail);
        when(repository.findByFlightRecordIdAndGuestId(10L, 1L)).thenReturn(photos);

        service.deletePhotosOfRecord(10L, 1L);

        var order = inOrder(repository, storage);
        order.verify(repository).deleteAll(photos);
        order.verify(repository).flush();
        order.verify(storage).deleteFile("originals/one.png");
        order.verify(storage).deleteFile("thumbnails/one.png");
        order.verify(storage).deleteFile("originals/two.jpg");
        verifyNoMoreInteractions(storage);
    }

    @Test
    void keepsDeletingWhenAFileCannotBeRemoved() {
        var first = Photo.from(metadata(10L, 0), new StoredPhotoDto(
                "one.png", "originals/one.png", null, "image/png", 100));
        var second = Photo.from(metadata(10L, 1), new StoredPhotoDto(
                "two.png", "originals/two.png", null, "image/png", 100));
        when(repository.findByFlightRecordIdAndGuestId(10L, 1L)).thenReturn(List.of(first, second));
        doThrow(new StorageException("파일 삭제에 실패했습니다.", new java.io.IOException()))
                .when(storage).deleteFile("originals/one.png");

        assertDoesNotThrow(() -> service.deletePhotosOfRecord(10L, 1L));
        verify(storage).deleteFile("originals/two.png");
    }

    @Test
    void doesNothingWhenRecordHasNoPhotos() {
        when(repository.findByFlightRecordIdAndGuestId(10L, 1L)).thenReturn(List.of());

        service.deletePhotosOfRecord(10L, 1L);

        verify(repository, never()).deleteAll(any());
        verifyNoInteractions(storage);
    }

    private PhotoRequestDto metadata(Long recordId, int order) {
        var dto = new PhotoRequestDto();
        ReflectionTestUtils.setField(dto, "guestId", 1L);
        ReflectionTestUtils.setField(dto, "flightRecordId", recordId);
        ReflectionTestUtils.setField(dto, "sortOrder", order);
        return dto;
    }
}
