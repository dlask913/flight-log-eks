package com.limnj.flight_record_service.record.client;

import com.limnj.flight_record_service.record.exception.PhotoCleanupException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

class MediaPhotoClientTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final MediaPhotoClient client = new MediaPhotoClient(builder, "http://media-service");

    @Test
    void sendsDeleteToInternalPhotoApi() {
        server.expect(requestTo("http://media-service/internal/photos?flightRecordId=10&guestId=1"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        client.deletePhotosOfRecord(10L, 1L);

        server.verify();
    }

    @Test
    void wrapsServerErrorAsPhotoCleanupException() {
        server.expect(requestTo("http://media-service/internal/photos?flightRecordId=10&guestId=1"))
                .andRespond(withServerError());

        assertThrows(PhotoCleanupException.class, () -> client.deletePhotosOfRecord(10L, 1L));
    }
}
