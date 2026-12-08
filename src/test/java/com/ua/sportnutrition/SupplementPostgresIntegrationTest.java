package com.ua.sportnutrition;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.sportnutrition.domain.Brand;
import com.ua.sportnutrition.domain.Supplement;
import com.ua.sportnutrition.repository.BrandJpaRepository;
import com.ua.sportnutrition.repository.SupplementJpaRepository;
import com.ua.sportnutrition.web.dto.SupplementRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class SupplementPostgresIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SupplementJpaRepository supplementJpaRepository;

    @Autowired
    private BrandJpaRepository brandJpaRepository;

    private Brand optimumNutrition;

    @BeforeEach
    void setUp() {
        supplementJpaRepository.deleteAll();
        brandJpaRepository.deleteAll();
        optimumNutrition = brandJpaRepository.save(new Brand(null, "Optimum Nutrition", "USA"));
    }

    @Test
    void crudLifecycle_worksEndToEndWithPostgres() throws Exception {
        SupplementRequest createRequest = new SupplementRequest(
                "Casein Gold Standard",
                "Optimum Nutrition",
                new BigDecimal("1950.00"),
                1820,
                "/images/casein-gold.jpg",
                "Міцелярний казеїн перед сном",
                "Протеїн",
                "Шоколад");

        String createdBody = mockMvc.perform(post("/api/supplements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Casein Gold Standard"))
                .andExpect(jsonPath("$.brand").value("Optimum Nutrition"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long createdId = objectMapper.readTree(createdBody).get("id").asLong();

        mockMvc.perform(get("/api/supplements/{id}", createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdId))
                .andExpect(jsonPath("$.flavor").value("Шоколад"));

        SupplementRequest updateRequest = new SupplementRequest(
                "Casein Gold Standard Updated",
                "Optimum Nutrition",
                new BigDecimal("2050.00"),
                1820,
                "/images/casein-gold.jpg",
                "Оновлений опис",
                "Протеїн",
                "Ваніль");

        mockMvc.perform(put("/api/supplements/{id}", createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Casein Gold Standard Updated"))
                .andExpect(jsonPath("$.price").value(2050.00));

        mockMvc.perform(delete("/api/supplements/{id}", createdId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/supplements/{id}", createdId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void pageSearchAndFilter_workEndToEndWithPostgres() throws Exception {
        for (int i = 1; i <= 25; i++) {
            supplementJpaRepository.save(new Supplement(
                    null,
                    i == 1 ? "Креатин моногідрат преміум" : "Добавка #" + i,
                    optimumNutrition,
                    BigDecimal.valueOf(400L + i * 30L),
                    500,
                    "/images/item.jpg",
                    i == 1 ? "Мікронізований креатин для сили" : "Стандартний опис " + i,
                    i <= 10 ? "Креатин" : "Протеїн",
                    "Без смаку"
            ));
        }

        mockMvc.perform(get("/api/supplements/page")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3));

        mockMvc.perform(get("/api/supplements/search")
                        .param("q", "креатин моногідрат"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Креатин моногідрат преміум"));

        mockMvc.perform(get("/api/supplements/page")
                        .param("category", "Креатин")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements").value(10))
                .andExpect(jsonPath("$.totalPages").value(2));
    }
}
