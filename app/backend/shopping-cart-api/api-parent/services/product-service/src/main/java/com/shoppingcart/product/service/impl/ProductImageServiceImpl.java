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
import com.shoppingcart.product.service.ProductImageService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ProductImageServiceImpl implements ProductImageService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductImageMapper productImageMapper;
    private final EntityManager entityManager;
    private final CloudinaryService cloudinaryService;

    @Override
    @Transactional(readOnly = true)
    public List<ProductImageResponse> getProductImages(Long productId) {
        ensureProductExists(productId);
        return productImageRepository.findAllByProductIdOrderByDisplayOrderAscIdAsc(productId)
                .stream()
                .map(productImageMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductImageResponse addProductImage(Long productId, Integer expectedProductVersion, ProductImageRequest request) {
        Product product = findProductForUpdate(productId, expectedProductVersion);
        if (request.getIsPrimary() == 1) {
            demoteCurrentPrimary(productId, null);
        }

        ProductImage image = productImageMapper.toEntity(request, product);
        
        // If image was uploaded to temp folder, rename to permanent location
        if (request.getPublicId() != null && request.getPublicId().startsWith("temp/")) {
            String newPublicId = "products/" + productId + "/" + request.getPublicId().substring(5);
            cloudinaryService.rename(request.getPublicId(), newPublicId);
            image.setPublicId(newPublicId);
            image.setImageUrl(cloudinaryService.buildUrl(newPublicId));
        }

        return productImageMapper.toResponse(productImageRepository.saveAndFlush(image));
    }

    @Override
    @Transactional
    public ProductImageResponse updateProductImage(Long productId, Long imageId, Integer expectedProductVersion, ProductImageRequest request) {
        findProductForUpdate(productId, expectedProductVersion);
        ProductImage image = findImage(productId, imageId);
        if (request.getIsPrimary() == 1) {
            demoteCurrentPrimary(productId, imageId);
        }

        // Handle publicId rename if provided and in temp folder
        if (request.getPublicId() != null && request.getPublicId().startsWith("temp/")) {
            String newPublicId = "products/" + productId + "/" + request.getPublicId().substring(5);
            cloudinaryService.rename(request.getPublicId(), newPublicId);
            image.setPublicId(newPublicId);
            image.setImageUrl(cloudinaryService.buildUrl(newPublicId));
        }

        productImageMapper.updateEntity(request, image);
        return productImageMapper.toResponse(productImageRepository.saveAndFlush(image));
    }

    @Override
    @Transactional
    public void deleteProductImage(Long productId, Long imageId, Integer expectedProductVersion) {
        findProductForUpdate(productId, expectedProductVersion);
        ProductImage image = findImage(productId, imageId);
        
        // Delete from Cloudinary if publicId exists
        if (image.getPublicId() != null) {
            cloudinaryService.delete(image.getPublicId());
        }
        
        productImageRepository.delete(image);
        productImageRepository.flush();
    }

    private Product findProductForUpdate(Long productId, Integer expectedVersion) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product with id %s not found".formatted(productId)));
        validateExpectedProductVersion(product, expectedVersion);

        entityManager.lock(product, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        return product;
    }

    private void ensureProductExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product with id %s not found".formatted(productId));
        }
    }

    private ProductImage findImage(Long productId, Long imageId) {
        return productImageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Image with id %s not found for product %s".formatted(imageId, productId)));
    }

    private void demoteCurrentPrimary(Long productId, Long imageIdToKeep) {
        productImageRepository.findByProductIdAndIsPrimary(productId, 1)
                .filter(currentPrimary -> !Objects.equals(currentPrimary.getId(), imageIdToKeep))
                .ifPresent(currentPrimary -> {
                    currentPrimary.setIsPrimary(0);
                    productImageRepository.flush();
                });
    }

    private void validateExpectedProductVersion(Product product, Integer expectedVersion) {
        if (!Objects.equals(product.getVersion(), expectedVersion)) {
            throw new ConflictException(
                    "Product has changed since it was retrieved. Reload it and retry with the current version.");
        }
    }
}
