package com.limnj.flight_record_service.record.service;

import com.limnj.flight_record_service.record.client.MediaPhotoClient;
import com.limnj.flight_record_service.record.entity.FlightRecord;
import com.limnj.flight_record_service.record.exception.FlightRecordNotFoundException;
import com.limnj.flight_record_service.record.exception.PhotoCleanupException;
import com.limnj.flight_record_service.record.repository.FlightRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FlightRecordServiceTest {
    private final FlightRecordRepository repository = mock(FlightRecordRepository.class);
    private final MediaPhotoClient mediaPhotoClient = mock(MediaPhotoClient.class);
    private final FlightRecordService service = new FlightRecordService(repository, mediaPhotoClient);

    @Test
    void deletesPhotosBeforeRecordOfSameGuest() {
        FlightRecord record = record(10L, 1L);
        when(repository.findById(10L)).thenReturn(Optional.of(record));

        service.deleteFlightRecord(10L, 1L);

        var order = inOrder(mediaPhotoClient, repository);
        order.verify(mediaPhotoClient).deletePhotosOfRecord(10L, 1L);
        order.verify(repository).delete(record);
    }

    @Test
    void treatsRecordOfAnotherGuestAsNotFound() {
        when(repository.findById(10L)).thenReturn(Optional.of(record(10L, 2L)));

        assertThrows(FlightRecordNotFoundException.class, () -> service.deleteFlightRecord(10L, 1L));
        verifyNoInteractions(mediaPhotoClient);
        verify(repository, never()).delete(any());
    }

    @Test
    void throwsNotFoundWhenRecordDoesNotExist() {
        when(repository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(FlightRecordNotFoundException.class, () -> service.deleteFlightRecord(10L, 1L));
        verifyNoInteractions(mediaPhotoClient);
    }

    @Test
    void keepsRecordWhenPhotoCleanupFails() {
        when(repository.findById(10L)).thenReturn(Optional.of(record(10L, 1L)));
        doThrow(new PhotoCleanupException(new RuntimeException("media down")))
                .when(mediaPhotoClient).deletePhotosOfRecord(10L, 1L);

        assertThrows(PhotoCleanupException.class, () -> service.deleteFlightRecord(10L, 1L));
        verify(repository, never()).delete(any());
    }

    private FlightRecord record(Long id, Long guestId) {
        FlightRecord record = new FlightRecord();
        ReflectionTestUtils.setField(record, "id", id);
        ReflectionTestUtils.setField(record, "guestId", guestId);
        return record;
    }
}
