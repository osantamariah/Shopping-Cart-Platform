package com.shoppingcart.product.service.impl;

import com.shoppingcart.product.dto.CreateProductRequest;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.dto.ProductFilter;
import com.shoppingcart.product.dto.ProductResponse;
import com.shoppingcart.product.dto.ProductSummaryResponse;
import com.shoppingcart.product.dto.UpdateProductRequest;
import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import com.shoppingcart.product.exception.ConflictException;
import com.shoppingcart.product.exception.ResourceNotFoundException;
import com.shoppingcart.product.mapper.ProductMapper;
import com.shoppingcart.product.repository.CategoryRepository;
import com.shoppingcart.product.repository.ProductRepository;
import com.shoppingcart.product.repository.specification.ProductSpecification;
import com.shoppingcart.product.service.ProductService;
import com.shoppingcart.product.util.SortValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        createExceptionMessage("Category", request.getCategoryId())));
        validateCategoryIsActive(category);

        Product productToSave = productMapper.toEntity(request, category);
        Product savedProduct = productRepository.save(productToSave);
        return productMapper.toResponse(savedProduct);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        createExceptionMessage("Product", productId)));
        return productMapper.toResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long productId, UpdateProductRequest request) {
        Product existingProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        createExceptionMessage("Product", productId)));

        validateExpectedVersion(existingProduct, request.getVersion());

        Category existingCategory = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        createExceptionMessage("Category", request.getCategoryId())));
        boolean categoryChanged = !Objects.equals(
                existingProduct.getCategory().getId(), existingCategory.getId());
        if (categoryChanged || request.getStatus() == PRODUCT_STATUS.ACTIVE) {
            validateCategoryIsActive(existingCategory);
        }

        productMapper.updateEntity(request, existingProduct, existingCategory);
        productRepository.flush();

        return productMapper.toResponse(existingProduct);
    }

    @Override
    @Transactional
    public void deactivateProduct(Long productId, Integer expectedVersion) {
        Product existingProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        createExceptionMessage("Product", productId)));

        validateExpectedVersion(existingProduct, expectedVersion);

        existingProduct.setStatus(PRODUCT_STATUS.INACTIVE);
        productRepository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> findAll(ProductFilter filter, Pageable pageable) {
        SortValidationUtils.validateSort(pageable, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES);
        Page<Product> products = productRepository.findAll(ProductSpecification.fromFilter(filter), pageable);
        Page<ProductSummaryResponse> summaries = products.map(productMapper::toSummary);
        return PageResponse.from(summaries);
    }

    private String createExceptionMessage(String resource, Object id) {
        return String.format("%s with id %s not found", resource, id);
    }

    private void validateExpectedVersion(Product product, Integer expectedVersion) {
        if (!Objects.equals(product.getVersion(), expectedVersion)) {
            throw new ConflictException(
                    "Product has changed since it was retrieved. Reload it and retry with the current version.");
        }
    }

    private void validateCategoryIsActive(Category category) {
        if (!Integer.valueOf(1).equals(category.getActive())) {
            throw new ConflictException("Products can only be assigned to an active category.");
        }
    }
}
