package com.shoppingcart.product.service.impl;

import com.shoppingcart.product.dto.*;
import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.ProductImage;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import com.shoppingcart.product.exception.ConflictException;
import com.shoppingcart.product.exception.InvalidRequestException;
import com.shoppingcart.product.exception.ResourceNotFoundException;
import com.shoppingcart.product.mapper.ProductMapper;
import com.shoppingcart.product.repository.CategoryRepository;
import com.shoppingcart.product.repository.ProductImageRepository;
import com.shoppingcart.product.repository.ProductRepository;
import com.shoppingcart.product.service.CloudinaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductImageRepository productImageRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private CloudinaryService cloudinaryService;

    @InjectMocks
    private ProductServiceImpl productService;

    private Category activeCategory;
    private Category inactiveCategory;
    private Product product;
    private CreateProductRequest createRequest;
    private UpdateProductRequest updateRequest;

    @BeforeEach
    void setUp() {
        activeCategory = new Category();
        activeCategory.setId(1L);
        activeCategory.setName("Electronics");
        activeCategory.setActive(1);

        inactiveCategory = new Category();
        inactiveCategory.setId(2L);
        inactiveCategory.setName("Inactive");
        inactiveCategory.setActive(0);

        product = new Product();
        product.setId(100L);
        product.setSku("SKU-001");
        product.setName("Test Product");
        product.setCategory(activeCategory);
        product.setStatus(PRODUCT_STATUS.ACTIVE);
        product.setVersion(1);

        createRequest = CreateProductRequest.builder()
                .sku("SKU-001")
                .name("Test Product")
                .description("A test product")
                .categoryId(1L)
                .price(new BigDecimal("99.99"))
                .currency("USD")
                .status(PRODUCT_STATUS.ACTIVE)
                .build();

        updateRequest = UpdateProductRequest.builder()
                .sku("SKU-001")
                .name("Updated Product")
                .description("Updated description")
                .categoryId(1L)
                .price(new BigDecimal("149.99"))
                .currency("USD")
                .status(PRODUCT_STATUS.ACTIVE)
                .version(1)
                .build();
    }

    @Test
    void createProductSuccess() {
        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(activeCategory));

        when(productMapper.toEntity(createRequest, activeCategory))
                .thenReturn(product);

        when(productRepository.save(any(Product.class)))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(ProductResponse.builder().id(100L).build());

        ProductResponse response = productService.createProduct(createRequest);

        assertNotNull(response);
        assertEquals(100L, response.getId());
        verify(categoryRepository).findById(1L);
        verify(productRepository).save(any(Product.class));
        verify(productMapper).toResponse(product);
    }

    @Test
    void createProductCategoryNotFound() {
        when(categoryRepository.findById(99L))
                .thenReturn(Optional.empty());

        CreateProductRequest request = CreateProductRequest.builder()
                .sku("SKU-001").name("Test").categoryId(99L)
                .price(new BigDecimal("10.00")).currency("USD")
                .status(PRODUCT_STATUS.ACTIVE).build();

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> productService.createProduct(request));

        assertTrue(ex.getMessage().contains("Category with id 99 not found"));

        verifyNoInteractions(productMapper, productRepository, productImageRepository, cloudinaryService);
    }

    @Test
    void createProductCategoryNotActive() {
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(inactiveCategory));
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("SKU-001").name("Test").categoryId(2L)
                .price(new BigDecimal("10.00")).currency("USD")
                .status(PRODUCT_STATUS.ACTIVE).build();

        ConflictException ex = assertThrows(ConflictException.class,
                () -> productService.createProduct(request));

        assertTrue(ex.getMessage().contains("active category"));

        verifyNoInteractions(productMapper, productRepository, productImageRepository, cloudinaryService);
    }

    @Test
    void createProductWithImagesTempRenameAndPrimary() {
        ProductImageRequest imgReq = ProductImageRequest.builder()
                .imageUrl("https://example.com/img.jpg")
                .publicId("temp/abc123")
                .isPrimary(1)
                .build();
        CreateProductRequest requestWithImages = CreateProductRequest.builder()
                .sku("SKU-001").name("Test").categoryId(1L)
                .price(new BigDecimal("10.00")).currency("USD")
                .status(PRODUCT_STATUS.ACTIVE)
                .images(List.of(imgReq))
                .build();

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(activeCategory));

        when(productMapper.toEntity(requestWithImages, activeCategory))
                .thenReturn(product);

        when(productRepository.save(any(Product.class)))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(ProductResponse.builder().id(100L).build());

        doNothing().when(cloudinaryService).rename("temp/abc123", "products/100/abc123");

        when(cloudinaryService.buildUrl("products/100/abc123"))
                .thenReturn("https://cdn.example.com/products/100/abc123");

        when(productImageRepository.findByProductIdAndIsPrimary(100L, 1))
                .thenReturn(Optional.empty());

        productService.createProduct(requestWithImages);

        verify(cloudinaryService).rename("temp/abc123", "products/100/abc123");
        verify(cloudinaryService).buildUrl("products/100/abc123");
        verify(productImageRepository).save(any(ProductImage.class));
        verify(productImageRepository).flush();
    }

    @Test
    void getProductSuccess() {
        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        when(productMapper.toResponse(product))
                .thenReturn(ProductResponse.builder().id(100L).build());

        ProductResponse response = productService.getProduct(100L);

        assertNotNull(response);
        assertEquals(100L, response.getId());
    }

    @Test
    void getProductNotFound() {
        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> productService.getProduct(999L));

        assertTrue(ex.getMessage().contains("Product with id 999 not found"));

        verifyNoInteractions(productMapper);
    }

    @Test
    void updateProductSuccess() {
        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(activeCategory));

        when(productMapper.toResponse(any(Product.class)))
                .thenReturn(ProductResponse.builder().id(100L).build());

        ProductResponse response = productService.updateProduct(100L, updateRequest);

        assertNotNull(response);
        verify(productMapper).updateEntity(updateRequest, product, activeCategory);
        verify(productRepository).flush();
    }

    @Test
    void updateProductNotFound() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> productService.updateProduct(999L, updateRequest));
        assertTrue(ex.getMessage().contains("Product with id 999 not found"));

        verify(productRepository).findById(999L);
        verifyNoInteractions(categoryRepository, productMapper);
    }

    @Test
    void updateProductVersionConflict() {
        Product mismatchedVersion = new Product();
        mismatchedVersion.setId(100L);
        mismatchedVersion.setVersion(5);
        mismatchedVersion.setCategory(activeCategory);

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(mismatchedVersion));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> productService.updateProduct(100L, updateRequest));
        assertTrue(ex.getMessage().contains("changed since it was retrieved"));

        verify(productRepository).findById(100L);
        verifyNoMoreInteractions(productRepository);
        verifyNoInteractions(categoryRepository, productMapper);
    }

    @Test
    void updateProductCategoryChangedValidatesActiveCategory() {
        Product productWithDifferentCategory = new Product();
        productWithDifferentCategory.setId(100L);
        productWithDifferentCategory.setVersion(1);
        productWithDifferentCategory.setCategory(inactiveCategory);

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(productWithDifferentCategory));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(activeCategory));

        productService.updateProduct(100L, updateRequest);

        verify(productMapper).updateEntity(updateRequest, productWithDifferentCategory, activeCategory);
    }

    @Test
    void updateProductCategoryNotFound() {
        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findById(99L))
                .thenReturn(Optional.empty());

        UpdateProductRequest requestWithBadCategory = UpdateProductRequest.builder()
                .sku("SKU-001").name("Test").categoryId(99L)
                .price(new BigDecimal("10.00")).currency("USD")
                .status(PRODUCT_STATUS.ACTIVE).version(1).build();

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> productService.updateProduct(100L, requestWithBadCategory));
        assertTrue(ex.getMessage().contains("Category with id 99 not found"));

        verifyNoInteractions(productMapper);
    }

    @Test
    void deactivateProductSuccess() {
        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        productService.deactivateProduct(100L, 1);

        assertEquals(PRODUCT_STATUS.INACTIVE, product.getStatus());
        verify(productRepository).flush();
    }

    @Test
    void deactivateProductNotFound() {
        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> productService.deactivateProduct(999L, 1));
        assertTrue(ex.getMessage().contains("Product with id 999 not found"));

        verify(productRepository).findById(999L);
        verifyNoMoreInteractions(productRepository);
    }

    @Test
    void deactivateProductVersionConflict() {
        Product mismatchedVersion = new Product();
        mismatchedVersion.setId(100L);
        mismatchedVersion.setVersion(5);

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(mismatchedVersion));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> productService.deactivateProduct(100L, 1));
        assertTrue(ex.getMessage().contains("changed since it was retrieved"));

        verify(productRepository).findById(100L);
        verifyNoMoreInteractions(productRepository);
    }

    @Test
    void findAllSuccess() {
        Page<Product> productPage = new PageImpl<>(List.of(product), PageRequest.of(0, 10), 1);

        when(productRepository.findAll(
                ArgumentMatchers.<Specification<Product>>any(),
                any(Pageable.class)
        )).thenReturn(productPage);

        when(productMapper.toSummary(product))
                .thenReturn(ProductSummaryResponse.builder().id(100L).build());

        PageResponse<ProductSummaryResponse> response = productService.findAll(
                ProductFilter.builder().build(), PageRequest.of(0, 10));

        assertNotNull(response);
        assertEquals(1, response.getTotalElements());
    }

    @Test
    void findAllInvalidSortThrows() {
        ProductFilter filter = ProductFilter.builder().build();
        Pageable pageable = PageRequest.of(0, 10, Sort.by("invalidField"));

        assertThrows(InvalidRequestException.class,
                () -> productService.findAll(filter, pageable));

        verifyNoInteractions(productRepository, productMapper);
    }
}