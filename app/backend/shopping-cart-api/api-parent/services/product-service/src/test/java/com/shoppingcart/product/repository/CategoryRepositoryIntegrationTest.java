package com.shoppingcart.product.repository;

import com.shoppingcart.product.entity.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class CategoryRepositoryIntegrationTest {

    @Container
    static final OracleContainer oracle = new OracleContainer(
            "gvenzl/oracle-free:23-slim-faststart")
            .withUsername("PRODUCT_SERVICE")
            .withPassword("product_service_test")
            .withStartupTimeout(Duration.ofMinutes(15));

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", oracle::getJdbcUrl);
        registry.add("spring.datasource.username", oracle::getUsername);
        registry.add("spring.datasource.password", oracle::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.jpa.properties.hibernate.default_schema", oracle::getUsername);
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("spring.liquibase.change-log",
                () -> "classpath:db/changelog/changelog-master.xml");
        registry.add("spring.liquibase.contexts", () -> "product-service");
    }

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void findBySlug_existingSeedCategory_returnsCategory() {
        Optional<Category> category = categoryRepository.findBySlug("electronics");

        assertTrue(category.isPresent());
        assertEquals("Electronics", category.orElseThrow().getName());
        assertEquals(1, category.orElseThrow().getActive());
    }

    @Test
    void findBySlug_missingSlug_returnsEmpty() {
        assertTrue(categoryRepository.findBySlug("missing-category").isEmpty());
    }

    @Test
    void findByActive_filtersActiveCategoriesAndPaginates() {
        Page<Category> page = categoryRepository.findByActive(
                1, PageRequest.of(0, 5));

        assertFalse(page.getContent().isEmpty());
        assertTrue(page.getContent().stream().allMatch(category -> category.getActive() == 1));
        assertTrue(page.getContent().size() <= 5);
        assertEquals(5, page.getSize());
    }

    @Test
    void save_duplicateSlug_throwsDataIntegrityViolationException() {
        Category duplicate = new Category();
        duplicate.setName("Duplicate Electronics");
        duplicate.setSlug("electronics");
        duplicate.setActive(1);

        assertThrows(DataIntegrityViolationException.class,
                () -> categoryRepository.saveAndFlush(duplicate));
    }

    @Test
    void save_activeCategoryOutsideAllowedConstraint_throwsDataIntegrityViolationException() {
        Category invalid = new Category();
        invalid.setName("Invalid Active Value");
        invalid.setSlug("invalid-active-value");
        invalid.setActive(2);

        assertThrows(DataIntegrityViolationException.class,
                () -> categoryRepository.saveAndFlush(invalid));
    }

    @Test
    void save_newActiveCategory_persistsAndGeneratesIdentity() {
        Category category = new Category();
        category.setName("Test Category");
        category.setSlug("test-category");
        category.setDescription("Category created by integration test");
        category.setActive(1);

        Category saved = categoryRepository.saveAndFlush(category);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals("test-category", saved.getSlug());
    }
}
