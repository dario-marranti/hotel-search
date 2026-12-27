package com.hotel.search.infrastructure.adapter.in.mcp;

import com.hotel.search.application.port.in.CountUseCase;
import com.hotel.search.application.port.in.SearchUseCase;
import com.hotel.search.domain.exception.SearchDomainException;
import com.hotel.search.domain.exception.SearchNotFoundException;
import com.hotel.search.domain.model.Search;
import com.hotel.search.domain.model.SearchCount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HotelSearchMcpToolsTest {

    @Mock
    private SearchUseCase searchUseCase;

    @Mock
    private CountUseCase countUseCase;

    private HotelSearchMcpTools tools;

    @BeforeEach
    void setUp() {
        tools = new HotelSearchMcpTools(searchUseCase, countUseCase);
    }

    @Test
    void searchHotels_shouldMapDomainSearchWithNullIdAndReturnResponse() {
        List<Integer> ages = List.of(30, 28);
        when(searchUseCase.search(any(Search.class))).thenReturn("search-123");

        McpToolDtos.SearchHotelsResponse response = tools.searchHotels(
                "hotel-1",
                "2026-05-10",
                "2026-05-15",
                2,
                ages
        );

        assertThat(response.searchId()).isEqualTo("search-123");

        ArgumentCaptor<Search> captor = ArgumentCaptor.forClass(Search.class);
        verify(searchUseCase).search(captor.capture());
        Search captured = captor.getValue();
        assertThat(captured.searchId()).isNull();
        assertThat(captured.hotelId()).isEqualTo("hotel-1");
        assertThat(captured.checkIn()).isEqualTo(LocalDate.of(2026, 5, 10));
        assertThat(captured.checkOut()).isEqualTo(LocalDate.of(2026, 5, 15));
        assertThat(captured.ages()).containsExactly(30, 28);
        verifyNoInteractions(countUseCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-a-date", "2026-13-01", "10-05-2026"})
    void searchHotels_shouldRejectInvalidCheckInDate(String invalidCheckIn) {
        assertThatThrownBy(() -> tools.searchHotels(
                "hotel-1",
                invalidCheckIn,
                "2026-05-15",
                2,
                List.of(30)
        )).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(searchUseCase);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void searchHotels_shouldRejectNullOrEmptyAges(List<Integer> invalidAges) {
        assertThatThrownBy(() -> tools.searchHotels(
                "hotel-1",
                "2026-05-10",
                "2026-05-15",
                1,
                invalidAges
        )).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(searchUseCase);
    }

    @Test
    void searchHotels_shouldRejectWhenCheckOutNotAfterCheckIn() {
        assertThatThrownBy(() -> tools.searchHotels(
                "hotel-1",
                "2026-05-15",
                "2026-05-15",
                1,
                List.of(35)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("checkIn must be before checkOut");

        verifyNoInteractions(searchUseCase);
    }

    @Test
    void countHotels_shouldReturnMappedCountResponse() {
        Search search = new Search(
                "search-123",
                "hotel-1",
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 15),
                List.of(30, 28)
        );
        when(countUseCase.count("search-123")).thenReturn(new SearchCount("search-123", search, 4L));

        McpToolDtos.CountHotelsResponse response = tools.countHotels("search-123");

        assertThat(response.searchId()).isEqualTo("search-123");
        assertThat(response.count()).isEqualTo(4L);
        verify(countUseCase).count("search-123");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void countHotels_shouldRejectBlankSearchId(String blankId) {
        assertThatThrownBy(() -> tools.countHotels(blankId))
                .isInstanceOf(IllegalArgumentException.class);

        verify(countUseCase, never()).count(any());
    }

    @Test
    void countHotels_shouldTranslateSearchNotFoundException() {
        when(countUseCase.count("missing-id"))
                .thenThrow(new SearchNotFoundException("missing-id"));

        assertThatThrownBy(() -> tools.countHotels("missing-id"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasCauseInstanceOf(SearchNotFoundException.class);
    }
}