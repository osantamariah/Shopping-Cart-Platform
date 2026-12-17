package com.shoppingcart.product.repository;

import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ProductRepositoryIntegrationTest {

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
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void findByName_existingSeedProduct_returnsProduct() {
        Optional<Product> product = productRepository.findByName("Wireless Mouse");

        assertTrue(product.isPresent());
        assertEquals("ELC-001", product.orElseThrow().getSku());
        assertEquals(PRODUCT_STATUS.ACTIVE, product.orElseThrow().getStatus());
    }

    @Test
    void findByName_missingName_returnsEmpty() {
        assertTrue(productRepository.findByName("Non Existent Product").isEmpty());
    }

    @Test
    void findAll_withSpecification_filtersByStatusAndCategory() {
        Category electronics = categoryRepository.findBySlug("electronics").orElseThrow();

        Specification<Product> spec = (root, query, cb) ->
                cb.and(
                        cb.equal(root.get("status"), PRODUCT_STATUS.ACTIVE),
                        cb.equal(root.get("category"), electronics)
                );

        Page<Product> page = productRepository.findAll(spec, PageRequest.of(0, 10));

        assertFalse(page.getContent().isEmpty());
        assertTrue(page.getContent().stream()
                .allMatch(p -> p.getStatus() == PRODUCT_STATUS.ACTIVE
                        && p.getCategory().getSlug().equals("electronics")));
    }

    @Test
    void findAll_withSpecification_returnsEmptyWhenNoMatch() {
        Category electronics = categoryRepository.findBySlug("electronics").orElseThrow();

        Specification<Product> spec = (root, query, cb) ->
                cb.and(
                        cb.equal(root.get("status"), PRODUCT_STATUS.DRAFT),
                        cb.equal(root.get("category"), electronics)
                );

        Page<Product> page = productRepository.findAll(spec, PageRequest.of(0, 10));

        assertTrue(page.getContent().isEmpty());
    }

    @Test
    void findAllStream_streamsAllProductsWithCategory() {
        Stream<Product> stream = productRepository.findAllStream(PageRequest.of(0, 5));

        List<Product> products = stream.toList();

        assertFalse(products.isEmpty());
        assertTrue(products.size() <= 5);
        assertTrue(products.stream().allMatch(p -> p.getCategory() != null));
    }

    @Test
    void save_duplicateSku_throwsDataIntegrityViolationException() {
        Category electronics = categoryRepository.findBySlug("electronics").orElseThrow();

        Product duplicate = new Product();
        duplicate.setCategory(electronics);
        duplicate.setSku("ELC-001");
        duplicate.setName("Duplicate Product");
        duplicate.setDescription("Duplicate SKU test");
        duplicate.setPrice(new BigDecimal("99.99"));
        duplicate.setCurrency("USD");
        duplicate.setStatus(PRODUCT_STATUS.ACTIVE);

        assertThrows(DataIntegrityViolationException.class,
                () -> productRepository.saveAndFlush(duplicate));
    }

    @Test
    void save_negativePrice_throwsDataIntegrityViolationException() {
        Category electronics = categoryRepository.findBySlug("electronics").orElseThrow();

        Product invalid = new Product();
        invalid.setCategory(electronics);
        invalid.setSku("INVALID-001");
        invalid.setName("Invalid Price Product");
        invalid.setDescription("Negative price test");
        invalid.setPrice(new BigDecimal("-10.00"));
        invalid.setCurrency("USD");
        invalid.setStatus(PRODUCT_STATUS.ACTIVE);

        assertThrows(DataIntegrityViolationException.class,
                () -> productRepository.saveAndFlush(invalid));
    }

    @Test
    void save_zeroPrice_persistsSuccessfully() {
        Category electronics = categoryRepository.findBySlug("electronics").orElseThrow();

        Product product = new Product();
        product.setCategory(electronics);
        product.setSku("ZERO-PRICE-001");
        product.setName("Zero Price Product");
        product.setDescription("Zero price test");
        product.setPrice(new BigDecimal("0.00"));
        product.setCurrency("USD");
        product.setStatus(PRODUCT_STATUS.ACTIVE);

        Product saved = productRepository.saveAndFlush(product);

        assertNotNull(saved.getId());
        assertEquals(new BigDecimal("0.00"), saved.getPrice());
    }

    @Test
    void save_draftProduct_persistsWithDraftStatus() {
        Category electronics = categoryRepository.findBySlug("electronics").orElseThrow();

        Product product = new Product();
        product.setCategory(electronics);
        product.setSku("DRAFT-001");
        product.setName("Draft Product");
        product.setDescription("Draft status test");
        product.setPrice(new BigDecimal("29.99"));
        product.setCurrency("USD");
        product.setStatus(PRODUCT_STATUS.DRAFT);

        Product saved = productRepository.saveAndFlush(product);

        assertNotNull(saved.getId());
        assertEquals(PRODUCT_STATUS.DRAFT, saved.getStatus());
    }
}
