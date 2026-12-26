package com.market.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.market.TestcontainersConfiguration;
import com.market.category.Category;
import com.market.category.CategoryRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class ProductControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    private Long categoryId;

    @BeforeEach
    void createCategory() {
        categoryId = categoryRepository.save(new Category("Телефоны")).getId();
    }

    @Test
    void returnsProductsSortedByName() throws Exception {
        Long booksId = categoryRepository.save(new Category("Книги")).getId();
        create("iPhone 15", "79990", categoryId);
        create("Atlas", "990", booksId);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Atlas", "iPhone 15")))
                .andExpect(jsonPath("$[*].category.name", contains("Книги", "Телефоны")));
    }

    @Test
    void loadsProductsAndCategoriesWithOneQuery() throws Exception {
        Long booksId = categoryRepository.save(new Category("Книги")).getId();
        Long shoesId = categoryRepository.save(new Category("Обувь")).getId();
        create("iPhone 15", "79990", categoryId);
        create("Atlas", "990", booksId);
        create("Runner", "5490", shoesId);
        entityManager.flush();
        entityManager.clear();
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].category.name", contains("Книги", "Обувь", "Телефоны")));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void returnsProductById() throws Exception {
        create("Atlas", "990", categoryId);
        Integer id = createAndGetId("iPhone 15", "79990", categoryId);

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("iPhone 15"))
                .andExpect(jsonPath("$.category.name").value("Телефоны"));
    }

    @Test
    void returnsNotFoundForUnknownId() throws Exception {
        mockMvc.perform(get("/api/v1/products/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Товар с id 999 не найден"));
    }

    @Test
    void createsProduct() throws Exception {
        create("  iPhone 15 ", "79990.50", categoryId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("iPhone 15"))
                .andExpect(jsonPath("$.price").value(79990.50))
                .andExpect(jsonPath("$.category.id").value(categoryId))
                .andExpect(jsonPath("$.category.name").value("Телефоны"));
    }

    @Test
    void returnsLocationOfCreatedProduct() throws Exception {
        ResultActions result = create("iPhone 15", "79990", categoryId);
        Integer id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");

        result.andExpect(header().string("Location", "http://localhost/api/v1/products/" + id));
    }

    @Test
    void allowsProductsWithSameName() throws Exception {
        create("iPhone 15", "79990", categoryId).andExpect(status().isCreated());
        create("iPhone 15", "69990", categoryId).andExpect(status().isCreated());
    }

    @Test
    void reportsAllEmptyFieldsAtOnce() throws Exception {
        create("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidFields[*].field", containsInAnyOrder("name", "price", "categoryId")))
                .andExpect(jsonPath("$.invalidFields[*].message",
                        containsInAnyOrder("Введите название", "Введите цену", "Выберите категорию")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "10.999", "12345678901"})
    void rejectsWrongPrice(String price) throws Exception {
        create("iPhone 15", price, categoryId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidFields[*].field", contains("price")));
    }

    @Test
    void rejectsUnknownCategory() throws Exception {
        create("iPhone 15", "79990", 999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Категория с id 999 не найдена"));
    }

    @Test
    void updatesProduct() throws Exception {
        Integer id = createAndGetId("iPhone 15", "79990", categoryId);
        Long smartphonesId = categoryRepository.save(new Category("Смартфоны")).getId();

        update(id, " iPhone 15 Pro ", "99990.50", smartphonesId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("iPhone 15 Pro"))
                .andExpect(jsonPath("$.price").value(99990.50))
                .andExpect(jsonPath("$.category.name").value("Смартфоны"));

        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(jsonPath("$.name").value("iPhone 15 Pro"))
                .andExpect(jsonPath("$.price").value(99990.50))
                .andExpect(jsonPath("$.category.name").value("Смартфоны"));
    }

    @Test
    void returnsNotFoundWhenUpdatingUnknownId() throws Exception {
        update(999, "iPhone 15", "79990", categoryId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Товар с id 999 не найден"));
    }

    @Test
    void rejectsUpdateToUnknownCategory() throws Exception {
        Integer id = createAndGetId("iPhone 15", "79990", categoryId);

        update(id, "iPhone 15", "79990", 999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Категория с id 999 не найдена"));
    }

    @Test
    void rejectsUpdateWithWrongFields() throws Exception {
        Integer id = createAndGetId("iPhone 15", "79990", categoryId);

        update(id, " ", "0", categoryId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidFields[*].field", containsInAnyOrder("name", "price")));
    }

    private ResultActions create(String name, String price, Long categoryId) throws Exception {
        return create(json(name, price, categoryId));
    }

    private ResultActions create(String json) throws Exception {
        return mockMvc.perform(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private Integer createAndGetId(String name, String price, Long categoryId) throws Exception {
        return JsonPath.read(create(name, price, categoryId)
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions update(Integer id, String name, String price, Long categoryId) throws Exception {
        return mockMvc.perform(put("/api/v1/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(name, price, categoryId)));
    }

    private String json(String name, String price, Long categoryId) {
        return """
                {"name": "%s", "price": %s, "categoryId": %d}
                """.formatted(name, price, categoryId);
    }
}
