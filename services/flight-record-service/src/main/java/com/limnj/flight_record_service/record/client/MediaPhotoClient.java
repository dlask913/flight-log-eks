package com.limnj.flight_record_service.record.client;

import com.limnj.flight_record_service.record.exception.PhotoCleanupException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// media-service 내부 API 호출
@Component
public class MediaPhotoClient {
    private final RestClient restClient;

    public MediaPhotoClient(RestClient.Builder builder, @Value("${media.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public void deletePhotosOfRecord(Long flightRecordId, Long guestId) {
        try {
            restClient.delete()
                    .uri(uri -> uri.path("/internal/photos")
                            .queryParam("flightRecordId", flightRecordId)
                            .queryParam("guestId", guestId)
                            .build())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new PhotoCleanupException(e);
        }
    }
}
