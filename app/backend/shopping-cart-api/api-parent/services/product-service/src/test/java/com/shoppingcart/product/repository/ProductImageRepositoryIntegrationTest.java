package com.shoppingcart.product.repository;

import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.ProductImage;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ProductImageRepositoryIntegrationTest {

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
    private ProductImageRepository productImageRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Product createTestProduct() {
        Category category = categoryRepository.findBySlug("electronics").orElseThrow();
        Product product = new Product();
        product.setCategory(category);
        product.setSku("TEST-IMG-" + System.nanoTime());
        product.setName("Test Product for Images");
        product.setDescription("Product created for image tests");
        product.setPrice(new BigDecimal("99.99"));
        product.setCurrency("USD");
        product.setStatus(PRODUCT_STATUS.ACTIVE);
        return productRepository.saveAndFlush(product);
    }

    private ProductImage createTestImage(Product product, String url, int displayOrder, int isPrimary) {
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setImageUrl(url);
        image.setAltText("Test image " + url);
        image.setDisplayOrder(displayOrder);
        image.setIsPrimary(isPrimary);
        return productImageRepository.saveAndFlush(image);
    }

    @Test
    void findAllByProductIdOrderByDisplayOrderAscIdAsc_returnsOrderedImages() {
        Product product = createTestProduct();
        createTestImage(product, "https://example.com/img3.jpg", 30, 0);
        createTestImage(product, "https://example.com/img1.jpg", 10, 0);
        createTestImage(product, "https://example.com/img2.jpg", 20, 1);

        List<ProductImage> images = productImageRepository.findAllByProductIdOrderByDisplayOrderAscIdAsc(product.getId());

        assertEquals(3, images.size());
        assertEquals("https://example.com/img1.jpg", images.get(0).getImageUrl());
        assertEquals("https://example.com/img2.jpg", images.get(1).getImageUrl());
        assertEquals("https://example.com/img3.jpg", images.get(2).getImageUrl());
    }

    @Test
    void findAllByProductIdOrderByDisplayOrderAscIdAsc_missingProduct_returnsEmpty() {
        List<ProductImage> images = productImageRepository.findAllByProductIdOrderByDisplayOrderAscIdAsc(99999L);

        assertTrue(images.isEmpty());
    }

    @Test
    void findAllByProductIdOrderByDisplayOrderAscIdAsc_sameDisplayOrder_ordersById() {
        Product product = createTestProduct();
        ProductImage img1 = createTestImage(product, "https://example.com/img1.jpg", 10, 0);
        ProductImage img2 = createTestImage(product, "https://example.com/img2.jpg", 10, 0);

        List<ProductImage> images = productImageRepository.findAllByProductIdOrderByDisplayOrderAscIdAsc(product.getId());

        assertEquals(2, images.size());
        assertTrue(images.get(0).getId() < images.get(1).getId());
    }

    @Test
    void findByIdAndProductId_existingImage_returnsImage() {
        Product product = createTestProduct();
        ProductImage saved = createTestImage(product, "https://example.com/test.jpg", 1, 0);

        Optional<ProductImage> found = productImageRepository.findByIdAndProductId(saved.getId(), product.getId());

        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
        assertEquals(product.getId(), found.get().getProduct().getId());
        assertEquals("https://example.com/test.jpg", found.get().getImageUrl());
    }

    @Test
    void findByIdAndProductId_wrongProductId_returnsEmpty() {
        Product product = createTestProduct();
        ProductImage saved = createTestImage(product, "https://example.com/test.jpg", 1, 0);

        Optional<ProductImage> found = productImageRepository.findByIdAndProductId(saved.getId(), 99999L);

        assertTrue(found.isEmpty());
    }

    @Test
    void findByIdAndProductId_missingImage_returnsEmpty() {
        Product product = createTestProduct();

        Optional<ProductImage> found = productImageRepository.findByIdAndProductId(99999L, product.getId());

        assertTrue(found.isEmpty());
    }

    @Test
    void findByProductIdAndIsPrimary_existingPrimary_returnsPrimaryImage() {
        Product product = createTestProduct();
        createTestImage(product, "https://example.com/secondary.jpg", 1, 0);
        ProductImage primary = createTestImage(product, "https://example.com/primary.jpg", 2, 1);

        Optional<ProductImage> found = productImageRepository.findByProductIdAndIsPrimary(product.getId(), 1);

        assertTrue(found.isPresent());
        assertEquals(primary.getId(), found.get().getId());
        assertEquals(1, found.get().getIsPrimary());
    }

    @Test
    void findByProductIdAndIsPrimary_noPrimary_returnsEmpty() {
        Product product = createTestProduct();
        createTestImage(product, "https://example.com/secondary.jpg", 1, 0);
        createTestImage(product, "https://example.com/secondary2.jpg", 2, 0);

        Optional<ProductImage> found = productImageRepository.findByProductIdAndIsPrimary(product.getId(), 1);

        assertTrue(found.isEmpty());
    }

    @Test
    void save_duplicatePrimaryForSameProduct_throwsDataIntegrityViolationException() {
        Product product = createTestProduct();
        createTestImage(product, "https://example.com/primary1.jpg", 1, 1);

        ProductImage duplicatePrimary = new ProductImage();
        duplicatePrimary.setProduct(product);
        duplicatePrimary.setImageUrl("https://example.com/primary2.jpg");
        duplicatePrimary.setAltText("Primary 2");
        duplicatePrimary.setDisplayOrder(2);
        duplicatePrimary.setIsPrimary(1);

        assertThrows(DataIntegrityViolationException.class,
                () -> productImageRepository.saveAndFlush(duplicatePrimary));
    }

    @Test
    void save_invalidIsPrimaryValue_throwsDataIntegrityViolationException() {
        Product product = createTestProduct();

        ProductImage invalid = new ProductImage();
        invalid.setProduct(product);
        invalid.setImageUrl("https://example.com/invalid.jpg");
        invalid.setAltText("Invalid primary");
        invalid.setDisplayOrder(1);
        invalid.setIsPrimary(2);

        assertThrows(DataIntegrityViolationException.class,
                () -> productImageRepository.saveAndFlush(invalid));
    }

    @Test
    void save_missingProduct_throwsDataIntegrityViolationException() {
        ProductImage invalid = new ProductImage();
        invalid.setProduct(null);
        invalid.setImageUrl("https://example.com/missing-product.jpg");
        invalid.setAltText("Missing product");
        invalid.setDisplayOrder(1);
        invalid.setIsPrimary(0);

        assertThrows(DataIntegrityViolationException.class,
                () -> productImageRepository.saveAndFlush(invalid));
    }

    @Test
    void save_newProductImage_persistsAndGeneratesIdentity() {
        Product product = createTestProduct();

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setImageUrl("https://example.com/new-image.jpg");
        image.setPublicId("cloudinary_id_123");
        image.setAltText("New test image");
        image.setDisplayOrder(5);
        image.setIsPrimary(0);

        ProductImage saved = productImageRepository.saveAndFlush(image);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals("https://example.com/new-image.jpg", saved.getImageUrl());
        assertEquals("cloudinary_id_123", saved.getPublicId());
        assertEquals(5, saved.getDisplayOrder());
        assertEquals(0, saved.getIsPrimary());
    }

    @Test
    void save_multipleImagesForProduct_allPersistedWithCorrectOrder() {
        Product product = createTestProduct();

        ProductImage img1 = new ProductImage();
        img1.setProduct(product);
        img1.setImageUrl("https://example.com/img1.jpg");
        img1.setAltText("Image 1");
        img1.setDisplayOrder(10);
        img1.setIsPrimary(0);

        ProductImage img2 = new ProductImage();
        img2.setProduct(product);
        img2.setImageUrl("https://example.com/img2.jpg");
        img2.setAltText("Image 2");
        img2.setDisplayOrder(20);
        img2.setIsPrimary(1);

        ProductImage saved1 = productImageRepository.saveAndFlush(img1);
        ProductImage saved2 = productImageRepository.saveAndFlush(img2);

        assertNotNull(saved1.getId());
        assertNotNull(saved2.getId());
        assertEquals(product.getId(), saved1.getProduct().getId());
        assertEquals(product.getId(), saved2.getProduct().getId());

        List<ProductImage> allImages = productImageRepository.findAllByProductIdOrderByDisplayOrderAscIdAsc(product.getId());
        assertEquals(2, allImages.size());
    }
}
