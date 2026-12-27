package com.hotel.search.infrastructure.adapter.in.mcp;

import com.hotel.search.application.port.in.CountUseCase;
import com.hotel.search.application.port.in.SearchUseCase;
import com.hotel.search.domain.exception.SearchNotFoundException;
import com.hotel.search.domain.model.Search;
import com.hotel.search.domain.model.SearchCount;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class HotelSearchMcpTools {

    private final SearchUseCase searchUseCase;
    private final CountUseCase countUseCase;

    public HotelSearchMcpTools(SearchUseCase searchUseCase, CountUseCase countUseCase) {
        this.searchUseCase = Objects.requireNonNull(searchUseCase, "searchUseCase is required");
        this.countUseCase = Objects.requireNonNull(countUseCase, "countUseCase is required");
    }

    @Tool(description = "Register a hotel availability search and return its searchId.")
    public McpToolDtos.SearchHotelsResponse searchHotels(
            @ToolParam(description = "Hotel identifier") String hotelId,
            @ToolParam(description = "Check-in date ISO-8601 (YYYY-MM-DD)") String checkIn,
            @ToolParam(description = "Check-out date ISO-8601 (YYYY-MM-DD)") String checkOut,
            @ToolParam(description = "Number of guests") int guests,
            @ToolParam(description = "Guest ages list") List<Integer> ages) {

        LocalDate checkInDate = parseIsoDate(checkIn, "checkIn");
        LocalDate checkOutDate = parseIsoDate(checkOut, "checkOut");
        if (!checkInDate.isBefore(checkOutDate)) {
            throw new IllegalArgumentException("checkIn must be before checkOut");
        }
        if (guests < 1) {
            throw new IllegalArgumentException("guests must be greater than or equal to 1");
        }

        if (ages == null || ages.isEmpty()) {
            throw new IllegalArgumentException("ages must not be empty");
        }

        Search domainSearch = new Search(
                null,
                hotelId,
                checkInDate,
                checkOutDate,
                ages
        );
        String searchId = searchUseCase.search(domainSearch);
        return new McpToolDtos.SearchHotelsResponse(searchId);
    }

    @Tool(description = "Return the recorded search count for a given searchId.")
    public McpToolDtos.CountHotelsResponse countHotels(
            @ToolParam(description = "Search identifier") String searchId) {
        if (searchId == null || searchId.isBlank()) {
            throw new IllegalArgumentException("searchId must not be blank");
        }
        try {
            SearchCount result = countUseCase.count(searchId);
            return new McpToolDtos.CountHotelsResponse(searchId, result.count());
        } catch (SearchNotFoundException ex) {
            throw new IllegalArgumentException("Search not found for id: " + searchId, ex);
        }
    }

    private LocalDate parseIsoDate(String raw, String field) {
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException | NullPointerException ex) {
            throw new IllegalArgumentException(field + " must be a valid ISO-8601 date", ex);
        }
    }
}