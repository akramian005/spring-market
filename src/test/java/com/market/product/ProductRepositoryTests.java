package com.market.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.market.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ProductRepositoryTests {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesProduct() {
        Long id = save("79990.50").getId();
        entityManager.flush();
        entityManager.clear();

        Product product = productRepository.findById(id).orElseThrow();

        assertThat(product.getName()).isEqualTo("iPhone 15");
        assertThat(product.getPrice()).isEqualByComparingTo("79990.50");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void rejectsPriceThatIsNotPositive(String price) {
        assertThatThrownBy(() -> save(price))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("products_price_check");
    }

    private Product save(String price) {
        return productRepository.save(new Product("iPhone 15", new BigDecimal(price)));
    }
}
