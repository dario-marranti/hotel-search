package com.hotel.search.application.service;

import com.hotel.search.application.port.out.SearchEventPublisher;
import com.hotel.search.domain.exception.SearchDomainException;
import com.hotel.search.domain.model.Search;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private SearchEventPublisher searchEventPublisher;

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchService(searchEventPublisher);
    }

    @Test
    void shouldGenerateUuidEnrichSearchAndPublish() {
        Search input = new Search(
                null,
                "HOTEL-01",
                LocalDate.of(2026, 7, 10),
                LocalDate.of(2026, 7, 15),
                List.of(32, 29, 5)
        );

        String searchId = searchService.search(input);

        assertNotNull(searchId);
        assertDoesNotThrow(() -> UUID.fromString(searchId));

        ArgumentCaptor<Search> captor = ArgumentCaptor.forClass(Search.class);
        verify(searchEventPublisher, times(1)).publish(captor.capture());

        Search published = captor.getValue();
        assertEquals(searchId, published.searchId());
        assertEquals("HOTEL-01", published.hotelId());
        assertEquals(List.of(32, 29, 5), published.ages());
    }

    @Test
    void shouldRejectNullSearchWithoutPublishing() {
        assertThrows(NullPointerException.class, () -> searchService.search(null));
        verifyNoInteractions(searchEventPublisher);
    }

    @Test
    void shouldRejectCheckOutEqualOrBeforeCheckInWithoutPublishing() {
        LocalDate date = LocalDate.of(2026, 7, 10);

        assertThrows(SearchDomainException.class,
                () -> new Search(null, "HOTEL-01", date, date, List.of(30)));
        verifyNoInteractions(searchEventPublisher);
    }

    @Test
    void shouldPropagatePublisherFailure() {
        Search input = new Search(
                null,
                "HOTEL-01",
                LocalDate.of(2026, 7, 10),
                LocalDate.of(2026, 7, 12),
                List.of(30)
        );
        doThrow(new RuntimeException("Kafka broker unavailable"))
                .when(searchEventPublisher).publish(any());

        assertThrows(RuntimeException.class, () -> searchService.search(input));
    }
}