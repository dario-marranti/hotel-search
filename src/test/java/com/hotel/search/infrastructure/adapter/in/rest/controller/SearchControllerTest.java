package com.hotel.search.infrastructure.adapter.in.rest.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.search.TestFixtures;
import com.hotel.search.application.port.in.CountUseCase;
import com.hotel.search.application.port.in.SearchUseCase;
import com.hotel.search.domain.exception.SearchNotFoundException;
import com.hotel.search.domain.model.SearchCount;
import com.hotel.search.infrastructure.adapter.in.rest.mapper.SearchRestMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
@Import({SearchRestMapper.class, GlobalExceptionHandler.class})
@DisplayName("SearchController integration tests")
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SearchUseCase searchUseCase;

    @MockitoBean
    private CountUseCase countUseCase;

    // -----------------------------------------------------------------------
    // POST /search
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("POST /search with valid payload returns 202 and searchId")
    void postSearchWithValidPayloadReturns202() throws Exception {
        given(searchUseCase.search(any())).willReturn(TestFixtures.SEARCH_ID);

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(TestFixtures.REQUEST_DTO)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.searchId").value(TestFixtures.SEARCH_ID));
    }

    @Test
    @DisplayName("POST /search with ISO-8601 dates returns 202 and searchId")
    void postSearchWithIso8601DatesReturns202() throws Exception {
        given(searchUseCase.search(any())).willReturn(TestFixtures.SEARCH_ID);

        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "2026-12-30",
                  "checkOut": "2027-01-02",
                  "ages": [35, 33]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.searchId").value(TestFixtures.SEARCH_ID));
    }

    @Test
    @DisplayName("POST /search with legacy dd/MM/yyyy dates during transition returns 202")
    void postSearchWithLegacyDateFormatReturns202() throws Exception {
        given(searchUseCase.search(any())).willReturn(TestFixtures.SEARCH_ID);

        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "30/12/2026",
                  "checkOut": "02/01/2027",
                  "ages": [35, 33]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.searchId").value(TestFixtures.SEARCH_ID));
    }

    @Test
    @DisplayName("POST /search with impossible legacy date returns 400 ProblemDetail")
    void postSearchWithImpossibleLegacyDateReturns400() throws Exception {
        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "31/02/2026",
                  "checkOut": "05/03/2026",
                  "ages": [30]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /search with unknown field guests returns 400 ProblemDetail")
    void postSearchWithUnknownGuestsFieldReturns400() throws Exception {
        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "2026-12-30",
                  "checkOut": "2027-01-02",
                  "guests": 2,
                  "ages": [35, 33]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /search with missing hotelId returns 400")
    void postSearchMissingHotelIdReturns400() throws Exception {
        String body = """
                {
                  "checkIn": "2023-12-29",
                  "checkOut": "2023-12-31",
                  "ages": [30, 29, 1, 3]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /search with checkIn after checkOut returns 400")
    void postSearchWithCheckInAfterCheckOutReturns400() throws Exception {
        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "2023-12-31",
                  "checkOut": "2023-12-29",
                  "ages": [30, 29]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /search with checkOut equal to checkIn returns 400")
    void postSearchWithCheckOutEqualToCheckInReturns400() throws Exception {
        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "2027-01-05",
                  "checkOut": "2027-01-05",
                  "ages": [30]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /search with empty ages returns 400")
    void postSearchEmptyAgesReturns400() throws Exception {
        String body = """
                {
                  "hotelId": "1234aBc",
                  "checkIn": "2023-12-29",
                  "checkOut": "2023-12-31",
                  "ages": []
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /search with non-alphanumeric hotelId returns 400")
    void postSearchNonAlphanumericHotelIdReturns400() throws Exception {
        String body = """
                {
                  "hotelId": "hotel<script>",
                  "checkIn": "2023-12-29",
                  "checkOut": "2023-12-31",
                  "ages": [30]
                }
                """;

        mockMvc.perform(post("/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // -----------------------------------------------------------------------
    // GET /count
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("GET /count with valid searchId returns 200 and ISO-8601 summary")
    void getCountValidSearchIdReturns200() throws Exception {
        SearchCount searchCount = new SearchCount(
                TestFixtures.SEARCH_ID, TestFixtures.SEARCH, 100L);
        given(countUseCase.count(eq(TestFixtures.SEARCH_ID))).willReturn(searchCount);

        mockMvc.perform(get("/count")
                        .param("searchId", TestFixtures.SEARCH_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchId").value(TestFixtures.SEARCH_ID))
                .andExpect(jsonPath("$.count").value(100))
                .andExpect(jsonPath("$.search.hotelId").value(TestFixtures.HOTEL_ID))
                .andExpect(jsonPath("$.search.checkIn").value(Matchers.matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.search.checkOut").value(Matchers.matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.search.guests").doesNotExist());
    }

    @Test
    @DisplayName("GET /count with unknown searchId returns 404 ProblemDetail")
    void getCountUnknownSearchIdReturns404() throws Exception {
        given(countUseCase.count(eq("unknown-id")))
                .willThrow(new SearchNotFoundException("unknown-id"));

        mockMvc.perform(get("/count")
                        .param("searchId", "unknown-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Search not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("SEARCH_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value(Matchers.containsString("unknown-id")));
    }

    @Test
    @DisplayName("GET /count with blank searchId returns 400")
    void getCountBlankSearchIdReturns400() throws Exception {
        mockMvc.perform(get("/count")
                        .param("searchId", "   "))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /count without searchId param returns 400")
    void getCountMissingSearchIdReturns400() throws Exception {
        mockMvc.perform(get("/count"))
                .andExpect(status().isBadRequest());
    }
}