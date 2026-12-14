package com.screensidekick.core.catalog.api;

import com.screensidekick.core.auth.security.JwtAuthenticationFilter;
import com.screensidekick.core.auth.service.JwtService;
import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.service.CatalogService;
import com.screensidekick.core.common.exception.ResourceNotFoundException;
import com.screensidekick.core.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogService catalogService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void searchReturns200WithMatchingTitles() throws Exception {
        var summary = new MediaSummaryDto(1396, MediaType.TV, "Breaking Bad", "Overview", LocalDate.of(2008, 1, 20), "/bb.jpg", new BigDecimal("8.90"));
        when(catalogService.searchTitles("Breaking Bad", MediaType.TV)).thenReturn(List.of(summary));

        mockMvc.perform(get("/api/v1/catalog/search")
                        .param("query", "Breaking Bad")
                        .param("type", "TV"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].externalId").value(1396))
                .andExpect(jsonPath("$[0].title").value("Breaking Bad"))
                .andExpect(jsonPath("$[0].mediaType").value("TV"));
    }

    @Test
    void searchBlankQueryReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/search").param("query", "   "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getDetailsNotFoundReturns404() throws Exception {
        when(catalogService.getTitleDetails(999999, MediaType.MOVIE))
                .thenThrow(new ResourceNotFoundException("MOVIE with id 999999 not found"));

        mockMvc.perform(get("/api/v1/catalog/MOVIE/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("MOVIE with id 999999 not found"));
    }

    @Test
    void getDetailsReturns200() throws Exception {
        var details = new MediaDetailDto(
                550, MediaType.MOVIE, "Fight Club", "An insomniac...",
                LocalDate.of(1999, 10, 15), List.of("Drama"),
                "/fc.jpg", new BigDecimal("8.40"), null
        );
        when(catalogService.getTitleDetails(550, MediaType.MOVIE)).thenReturn(details);

        mockMvc.perform(get("/api/v1/catalog/MOVIE/550"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fight Club"))
                .andExpect(jsonPath("$.genres[0]").value("Drama"));
    }
}
