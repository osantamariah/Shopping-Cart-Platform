package com.shoppingcart.product.service.impl;

import com.shoppingcart.product.dto.ProductImageRequest;
import com.shoppingcart.product.dto.ProductImageResponse;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.ProductImage;
import com.shoppingcart.product.exception.ConflictException;
import com.shoppingcart.product.exception.ResourceNotFoundException;
import com.shoppingcart.product.mapper.ProductImageMapper;
import com.shoppingcart.product.repository.ProductImageRepository;
import com.shoppingcart.product.repository.ProductRepository;
import com.shoppingcart.product.service.CloudinaryService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductImageServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductImageRepository productImageRepository;
    @Mock
    private ProductImageMapper productImageMapper;
    @Mock
    private EntityManager entityManager;
    @Mock
    private CloudinaryService cloudinaryService;

    @InjectMocks
    private ProductImageServiceImpl service;

    private Product product;
    private ProductImageRequest request;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(100L);
        product.setVersion(1);
        request = ProductImageRequest.builder()
                .imageUrl("https://example.com/image.jpg")
                .altText("Example")
                .displayOrder(1)
                .isPrimary(0)
                .build();
    }

    @Test
    void getProductImagesProductExistsReturnsMappedImages() {
        ProductImage image = new ProductImage();
        image.setId(10L);
        ProductImageResponse response = ProductImageResponse.builder().id(10L).build();

        when(productRepository.existsById(100L)).thenReturn(true);
        when(productImageRepository.findAllByProductIdOrderByDisplayOrderAscIdAsc(100L))
                .thenReturn(List.of(image));
        when(productImageMapper.toResponse(image)).thenReturn(response);

        assertEquals(List.of(response), service.getProductImages(100L));
    }

    @Test
    void getProductImagesProductMissingThrowsNotFound() {
        when(productRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.getProductImages(999L));

        verifyNoInteractions(productImageRepository, productImageMapper, cloudinaryService);
    }

    @Test
    void addProductImageSuccess() {
        ProductImage image = new ProductImage();
        ProductImageResponse response = ProductImageResponse.builder().id(10L).build();

        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(productImageMapper.toEntity(request, product)).thenReturn(image);
        when(productImageRepository.saveAndFlush(image)).thenReturn(image);
        when(productImageMapper.toResponse(image)).thenReturn(response);

        assertEquals(response, service.addProductImage(100L, 1, request));

        verify(entityManager).lock(product, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        verify(productImageRepository).saveAndFlush(image);
    }

    @Test
    void addProductImageVersionConflictStopsDownstreamWork() {
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));

        assertThrows(ConflictException.class, () -> service.addProductImage(100L, 2, request));

        verifyNoInteractions(entityManager, productImageRepository, productImageMapper, cloudinaryService);
    }

    @Test
    void addPrimaryImageDemotesCurrentPrimary() {
        ProductImage currentPrimary = new ProductImage();
        currentPrimary.setId(5L);
        currentPrimary.setIsPrimary(1);
        ProductImage image = new ProductImage();
        ProductImageRequest primaryRequest = ProductImageRequest.builder()
                .imageUrl("https://example.com/primary.jpg")
                .displayOrder(1)
                .isPrimary(1)
                .build();

        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(productImageRepository.findByProductIdAndIsPrimary(100L, 1))
                .thenReturn(Optional.of(currentPrimary));
        when(productImageMapper.toEntity(primaryRequest, product)).thenReturn(image);
        when(productImageRepository.saveAndFlush(image)).thenReturn(image);
        when(productImageMapper.toResponse(image))
                .thenReturn(ProductImageResponse.builder().id(10L).build());

        service.addProductImage(100L, 1, primaryRequest);

        assertEquals(0, currentPrimary.getIsPrimary());
        verify(productImageRepository).flush();
        verify(productImageRepository).saveAndFlush(image);
    }

    @Test
    void updateProductImageMissingImageThrowsNotFound() {
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(productImageRepository.findByIdAndProductId(999L, 100L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.updateProductImage(100L, 999L, 1, request));

        verifyNoInteractions(productImageMapper, cloudinaryService);
    }

    @Test
    void deleteProductImageSuccessDeletesCloudinaryAndRepositoryRecord() {
        ProductImage image = new ProductImage();
        image.setPublicId("products/100/image");

        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(productImageRepository.findByIdAndProductId(10L, 100L))
                .thenReturn(Optional.of(image));

        service.deleteProductImage(100L, 10L, 1);

        verify(cloudinaryService).delete("products/100/image");
        verify(productImageRepository).delete(image);
        verify(productImageRepository).flush();
    }

    @Test
    void deleteProductImageMissingProductThrowsNotFound() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.deleteProductImage(999L, 10L, 1));

        verifyNoInteractions(productImageRepository, productImageMapper, cloudinaryService);
    }
}
