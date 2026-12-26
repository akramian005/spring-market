package com.market.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.market.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class CategoryControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @MockitoSpyBean
    private CategoryRepository categoryRepository;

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
        Integer id = createAndGetId("Телефоны");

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
    void rejectsDuplicateNameMissedByServiceCheck() throws Exception {
        create("Телефоны");
        doReturn(false).when(categoryRepository).existsByNameIgnoreCase(any());

        create("ТЕЛЕФОНЫ")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Запись конфликтует с уже существующей"));
    }

    @Test
    void ignoresSpacesAroundName() throws Exception {
        create("Телефоны");

        create("  Телефоны ").andExpect(status().isConflict());
        create(" Книги ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Книги"));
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

    @Test
    void updatesCategory() throws Exception {
        Integer id = createAndGetId("Телефоны");

        update(id, "Смартфоны")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Смартфоны"));

        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/v1/categories/{id}", id))
                .andExpect(jsonPath("$.name").value("Смартфоны"));
    }

    @Test
    void updatesOnlyLetterCase() throws Exception {
        Integer id = createAndGetId("телефоны");

        update(id, "Телефоны")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Телефоны"));
    }

    @Test
    void rejectsUpdateToNameOfAnotherCategory() throws Exception {
        create("Книги");
        Integer id = createAndGetId("Телефоны");

        update(id, "книги")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Категория «книги» уже есть"));
    }

    @Test
    void rejectsUpdateToBlankName() throws Exception {
        Integer id = createAndGetId("Телефоны");

        update(id, "   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidFields[0].field").value("name"));
    }

    @Test
    void returnsNotFoundWhenUpdatingUnknownId() throws Exception {
        update(999, "Телефоны")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Категория с id 999 не найдена"));
    }

    @Test
    void hidesDetailsOfUnexpectedErrorAndLogsThem(CapturedOutput output) throws Exception {
        doThrow(new IllegalStateException("internal details")).when(categoryRepository).findAll(any(Sort.class));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Что-то пошло не так. Попробуйте позже"))
                .andExpect(content().string(not(containsString("internal details"))));

        assertThat(output).contains("Unexpected error", "at com.market.category.CategoryControllerTests");
    }

    private ResultActions create(String name) throws Exception {
        return mockMvc.perform(post("/api/v1/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(name)));
    }

    private Integer createAndGetId(String name) throws Exception {
        return JsonPath.read(create(name).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions update(Integer id, String name) throws Exception {
        return mockMvc.perform(put("/api/v1/categories/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(name)));
    }

    private String json(String name) {
        return "{\"name\": \"%s\"}".formatted(name);
    }
}
