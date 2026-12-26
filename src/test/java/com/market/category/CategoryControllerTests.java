package com.market.category;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.market.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class CategoryControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsCategory() throws Exception {
        create("Телефоны")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Телефоны"));
    }

    @Test
    void returnsCategoriesSortedByName() throws Exception {
        create("Телефоны");
        create("Книги");

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Книги", "Телефоны")));
    }

    @Test
    void returnsCategoryById() throws Exception {
        create("Книги");
        Integer id = JsonPath.read(create("Телефоны").andReturn().getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/v1/categories/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Телефоны"));
    }

    @Test
    void returnsNotFoundForUnknownId() throws Exception {
        mockMvc.perform(get("/api/v1/categories/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Категория с id 999 не найдена"));
    }

    @Test
    void rejectsDuplicateNameIgnoringCase() throws Exception {
        create("Телефоны");

        create("ТЕЛЕФОНЫ")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Категория «ТЕЛЕФОНЫ» уже есть"));
    }

    @Test
    void rejectsBlankName() throws Exception {
        create("   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidFields[0].field").value("name"))
                .andExpect(jsonPath("$.invalidFields[0].message").value("Введите название"));

        mockMvc.perform(get("/api/v1/categories")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void rejectsNameLongerThan100Characters() throws Exception {
        create("a".repeat(100)).andExpect(status().isCreated());
        create("a".repeat(101))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidFields[0].field").value("name"))
                .andExpect(jsonPath("$.invalidFields[0].message").value("Название не должно быть длиннее 100 символов"));
    }

    private ResultActions create(String name) throws Exception {
        return mockMvc.perform(post("/api/v1/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"%s\"}".formatted(name)));
    }
}
