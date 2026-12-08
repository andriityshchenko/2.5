package com.ua.sportnutrition.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.sportnutrition.exception.SupplementNotFoundException;
import com.ua.sportnutrition.service.SupplementService;
import com.ua.sportnutrition.web.dto.CategoryCountDto;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import com.ua.sportnutrition.web.dto.PageDto;
import com.ua.sportnutrition.web.dto.SupplementCardDto;
import com.ua.sportnutrition.web.dto.SupplementDetailDto;
import com.ua.sportnutrition.web.dto.SupplementRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupplementController.class)
class SupplementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @SuppressWarnings("removal")
    @MockBean
    private SupplementService supplementService;

    @Test
    void list_withoutCategory_returns200AndListOfCards() throws Exception {
        List<SupplementCardDto> cards = List.of(
                new SupplementCardDto(1L, "100% Whey Gold Standard", "Optimum Nutrition",
                        new BigDecimal("1850.00"), "/images/whey-gold.jpg"),
                new SupplementCardDto(2L, "Creatine Monohydrate", "Universal Nutrition",
                        new BigDecimal("620.00"), "/images/creatine-universal.jpg")
        );
        when(supplementService.findAll(null)).thenReturn(cards);

        mockMvc.perform(get("/api/supplements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("100% Whey Gold Standard"))
                .andExpect(jsonPath("$[0].brand").value("Optimum Nutrition"))
                .andExpect(jsonPath("$[1].name").value("Creatine Monohydrate"));

        verify(supplementService).findAll(null);
    }

    @Test
    void list_withCategoryFilter_returns200AndFilteredCards() throws Exception {
        List<SupplementCardDto> filtered = List.of(
                new SupplementCardDto(2L, "Creatine Monohydrate", "Universal Nutrition",
                        new BigDecimal("620.00"), "/images/creatine-universal.jpg")
        );
        when(supplementService.findAll("Креатин")).thenReturn(filtered);

        mockMvc.perform(get("/api/supplements").param("category", "Креатин"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Creatine Monohydrate"));

        verify(supplementService).findAll("Креатин");
    }

    @Test
    void page_returns200WithPageDtoMetadataAndSorting() throws Exception {
        PageDto<SupplementCardDto> pageDto = new PageDto<>(
                List.of(new SupplementCardDto(2L, "Creatine Monohydrate", "Universal Nutrition",
                        new BigDecimal("620.00"), "/images/creatine-universal.jpg")),
                1,
                5,
                25,
                5
        );
        Pageable expectedPageable = PageRequest.of(1, 5, Sort.by(Sort.Order.asc("price")));
        when(supplementService.findPage("Креатин", null, expectedPageable)).thenReturn(pageDto);

        mockMvc.perform(get("/api/supplements/page")
                        .param("category", "Креатин")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Creatine Monohydrate"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(5));

        verify(supplementService).findPage("Креатин", null, expectedPageable);
    }

    @Test
    void search_withQuery_returns200AndResults() throws Exception {
        List<SupplementCardDto> found = List.of(
                new SupplementCardDto(1L, "100% Whey Gold Standard", "Optimum Nutrition",
                        new BigDecimal("1850.00"), "/images/whey-gold.jpg")
        );
        when(supplementService.search("протеїн")).thenReturn(found);

        mockMvc.perform(get("/api/supplements/search").param("q", "протеїн"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("100% Whey Gold Standard"));

        verify(supplementService).search("протеїн");
    }

    @Test
    void search_withoutQueryParam_returns400WithStructuredError() throws Exception {
        mockMvc.perform(get("/api/supplements/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.details").isArray());

        verify(supplementService, never()).search(any());
    }

    @Test
    void discounted_returns200WithPagedDiscountedDtos() throws Exception {
        PageDto<DiscountedSupplementDto> discounted = new PageDto<>(
                List.of(new DiscountedSupplementDto(
                        1L, "100% Whey Gold Standard", "Optimum Nutrition",
                        new BigDecimal("1850.00"), new BigDecimal("1572.50"), "Протеїн")),
                0,
                10,
                1,
                1
        );
        when(supplementService.findDiscounted(any(Pageable.class))).thenReturn(discounted);

        mockMvc.perform(get("/api/supplements/discounted"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].discountedPrice").value(1572.50))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void count_returns200WithCategoryCount() throws Exception {
        when(supplementService.countByCategory("Протеїн")).thenReturn(new CategoryCountDto("Протеїн", 5));

        mockMvc.perform(get("/api/supplements/count").param("category", "Протеїн"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Протеїн"))
                .andExpect(jsonPath("$.count").value(5));
    }

    @Test
    void getOne_whenExists_returns200WithDetails() throws Exception {
        SupplementDetailDto detail = sampleDetail(1L);
        when(supplementService.findById(1L)).thenReturn(detail);

        mockMvc.perform(get("/api/supplements/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("100% Whey Gold Standard"))
                .andExpect(jsonPath("$.brand").value("Optimum Nutrition"))
                .andExpect(jsonPath("$.price").value(1850.00))
                .andExpect(jsonPath("$.weightGrams").value(2270))
                .andExpect(jsonPath("$.category").value("Протеїн"))
                .andExpect(jsonPath("$.flavor").value("Подвійний шоколад"));

        verify(supplementService).findById(1L);
    }

    @Test
    void getOne_whenNotFound_returns404WithStructuredError() throws Exception {
        when(supplementService.findById(999L)).thenThrow(new SupplementNotFoundException(999L));

        mockMvc.perform(get("/api/supplements/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Добавку з id=999 не знайдено"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details", hasSize(0)));

        verify(supplementService).findById(999L);
    }

    @Test
    void getOne_whenIdIsNotNumeric_returns400WithStructuredError() throws Exception {
        mockMvc.perform(get("/api/supplements/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Некоректне значення параметра 'id'"))
                .andExpect(jsonPath("$.details").isArray());

        verify(supplementService, never()).findById(any());
    }

    @Test
    void create_whenValidRequest_returns201WithCreatedDetails() throws Exception {
        SupplementRequest request = sampleValidRequest();
        SupplementDetailDto created = sampleDetail(6L);
        when(supplementService.create(any(SupplementRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/supplements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(6))
                .andExpect(jsonPath("$.name").value("100% Whey Gold Standard"))
                .andExpect(jsonPath("$.category").value("Протеїн"));

        verify(supplementService).create(any(SupplementRequest.class));
    }

    @Test
    void create_whenInvalidRequest_returns400WithValidationDetails() throws Exception {
        SupplementRequest invalid = new SupplementRequest(
                "",
                "   ",
                new BigDecimal("-50.00"),
                0,
                "/images/whey-gold.jpg",
                "Опис",
                "",
                "Шоколад");

        mockMvc.perform(post("/api/supplements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Помилка валідації запиту"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.details", hasItem("name: Назва добавки не може бути порожньою")))
                .andExpect(jsonPath("$.details", hasItem("price: Ціна має бути додатною")));

        verify(supplementService, never()).create(any());
    }

    @Test
    void create_whenMalformedJson_returns400WithStructuredError() throws Exception {
        mockMvc.perform(post("/api/supplements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Некоректний формат JSON у тілі запиту"))
                .andExpect(jsonPath("$.details").isArray());

        verify(supplementService, never()).create(any());
    }

    @Test
    void update_whenValidAndExists_returns200WithUpdatedDetails() throws Exception {
        SupplementRequest request = sampleValidRequest();
        SupplementDetailDto updated = sampleDetail(1L);
        when(supplementService.update(eq(1L), any(SupplementRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/supplements/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("100% Whey Gold Standard"));

        verify(supplementService).update(eq(1L), any(SupplementRequest.class));
    }

    @Test
    void update_whenNotFound_returns404WithStructuredError() throws Exception {
        SupplementRequest request = sampleValidRequest();
        when(supplementService.update(eq(999L), any(SupplementRequest.class)))
                .thenThrow(new SupplementNotFoundException(999L));

        mockMvc.perform(put("/api/supplements/{id}", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Добавку з id=999 не знайдено"))
                .andExpect(jsonPath("$.details").isArray());

        verify(supplementService).update(eq(999L), any(SupplementRequest.class));
    }

    @Test
    void update_whenInvalidRequest_returns400WithValidationDetails() throws Exception {
        SupplementRequest invalid = new SupplementRequest(
                "",
                "Optimum Nutrition",
                null,
                2270,
                "/images/whey-gold.jpg",
                "Опис",
                "Протеїн",
                "Ваніль");

        mockMvc.perform(put("/api/supplements/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details", hasItem("name: Назва добавки не може бути порожньою")))
                .andExpect(jsonPath("$.details", hasItem("price: Ціна є обов'язковою")));

        verify(supplementService, never()).update(any(), any());
    }

    @Test
    void delete_whenExists_returns204NoContent() throws Exception {
        doNothing().when(supplementService).delete(3L);

        mockMvc.perform(delete("/api/supplements/{id}", 3L))
                .andExpect(status().isNoContent());

        verify(supplementService).delete(3L);
    }

    @Test
    void delete_whenNotFound_returns404WithStructuredError() throws Exception {
        doThrow(new SupplementNotFoundException(999L)).when(supplementService).delete(999L);

        mockMvc.perform(delete("/api/supplements/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Добавку з id=999 не знайдено"))
                .andExpect(jsonPath("$.details").isArray());

        verify(supplementService).delete(999L);
    }

    private static SupplementDetailDto sampleDetail(Long id) {
        return new SupplementDetailDto(
                id,
                "100% Whey Gold Standard",
                "Optimum Nutrition",
                new BigDecimal("1850.00"),
                2270,
                "/images/whey-gold.jpg",
                "Преміальний сироватковий протеїн із високим вмістом BCAA.",
                "Протеїн",
                "Подвійний шоколад");
    }

    private static SupplementRequest sampleValidRequest() {
        return new SupplementRequest(
                "100% Whey Gold Standard",
                "Optimum Nutrition",
                new BigDecimal("1850.00"),
                2270,
                "/images/whey-gold.jpg",
                "Преміальний сироватковий протеїн із високим вмістом BCAA.",
                "Протеїн",
                "Подвійний шоколад");
    }
}
