package com.hotel.search.infrastructure.adapter.in.mcp;

import java.time.LocalDate;
import java.util.List;

public final class McpToolDtos {

    private McpToolDtos() {
    }

    public record SearchHotelsRequest(
            String hotelId,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            List<Integer> ages
    ) {
    }

    public record SearchHotelsResponse(String searchId) {
    }

    public record CountHotelsResponse(String searchId, long count) {
    }
}