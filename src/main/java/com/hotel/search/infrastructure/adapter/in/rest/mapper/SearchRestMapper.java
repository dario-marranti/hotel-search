package com.hotel.search.infrastructure.adapter.in.rest.mapper;

import com.hotel.search.domain.model.Search;
import com.hotel.search.domain.model.SearchCount;
import com.hotel.search.infrastructure.adapter.in.rest.dto.CountResponseDTO;
import com.hotel.search.infrastructure.adapter.in.rest.dto.SearchRequestDTO;
import com.hotel.search.infrastructure.adapter.in.rest.dto.SearchSummaryDTO;

public class SearchRestMapper {

    public Search toDomain(SearchRequestDTO dto) {
        return new Search(
                null,
                dto.hotelId(),
                dto.checkIn(),
                dto.checkOut(),
                dto.ages()
        );
    }

    public CountResponseDTO toCountResponseDTO(SearchCount searchCount) {
        Search domainSearch = searchCount.search();
        SearchSummaryDTO summaryDTO = new SearchSummaryDTO(
                domainSearch.hotelId(),
                domainSearch.checkIn(),
                domainSearch.checkOut(),
                domainSearch.ages()
        );
        return new CountResponseDTO(
                searchCount.searchId(),
                summaryDTO,
                searchCount.count()
        );
    }
}