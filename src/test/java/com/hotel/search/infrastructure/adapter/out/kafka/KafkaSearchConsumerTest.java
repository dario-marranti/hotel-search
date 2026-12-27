package com.hotel.search.infrastructure.adapter.out.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hotel.search.application.port.out.SearchRepository;
import com.hotel.search.domain.model.Search;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaSearchConsumerTest {

    @Mock
    private SearchRepository searchRepository;

    private KafkaSearchConsumer consumer;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        consumer = new KafkaSearchConsumer(searchRepository, objectMapper);
    }

    @Test
    void shouldPersistValidSearchEvent() {
        String payload = """
                {
                  "searchId": "550e8400-e29b-41d4-a716-446655440000",
                  "hotelId": "HOTEL-01",
                  "checkIn": "2026-08-01",
                  "checkOut": "2026-08-05",
                  "ages": [35, 33]
                }
                """;

        consumer.consume(payload);

        verify(searchRepository).save(new Search(
                "550e8400-e29b-41d4-a716-446655440000",
                "HOTEL-01",
                LocalDate.of(2026, 8, 1),
                LocalDate.of(2026, 8, 5),
                List.of(35, 33)
        ));
    }

    @Test
    void shouldThrowIllegalArgumentExceptionOnMalformedJsonForDltRouting() {
        assertThrows(IllegalArgumentException.class, () -> consumer.consume("{invalid-json"));
        verifyNoInteractions(searchRepository);
    }

    @Test
    void shouldIgnoreDuplicateSearchIdConstraintViolation() {
        String payload = """
                {
                  "searchId": "550e8400-e29b-41d4-a716-446655440000",
                  "hotelId": "HOTEL-01",
                  "checkIn": "2026-08-01",
                  "checkOut": "2026-08-05",
                  "ages": [35]
                }
                """;
        DataIntegrityViolationException duplicateEx = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"uq_hotel_search_search_id\"")
        );
        doThrow(duplicateEx).when(searchRepository).save(any());

        assertDoesNotThrow(() -> consumer.consume(payload));
    }

    @Test
    void shouldRethrowNonDuplicateIntegrityViolation() {
        String payload = """
                {
                  "searchId": "550e8400-e29b-41d4-a716-446655440000",
                  "hotelId": "HOTEL-01",
                  "checkIn": "2026-08-01",
                  "checkOut": "2026-08-05",
                  "ages": [35]
                }
                """;
        DataIntegrityViolationException otherEx = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("ERROR: new row violates check constraint \"chk_hotel_search_dates\"")
        );
        doThrow(otherEx).when(searchRepository).save(any());

        assertThrows(DataIntegrityViolationException.class, () -> consumer.consume(payload));
    }

    @Test
    void shouldHaveFallbackTopicAlignedWithApplicationYml() throws NoSuchMethodException {
        Method consumeMethod = KafkaSearchConsumer.class.getMethod("consume", String.class);
        KafkaListener listener = consumeMethod.getAnnotation(KafkaListener.class);

        assertNotNull(listener);
        assertEquals("${hotel.search.kafka.topic:hotel_availability_searches}", listener.topics()[0]);
    }
}