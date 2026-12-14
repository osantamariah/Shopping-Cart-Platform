package com.shoppingcart.product.service;

import com.shoppingcart.product.dto.CreateProductRequest;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.dto.ProductFilter;
import com.shoppingcart.product.dto.ProductResponse;
import com.shoppingcart.product.dto.ProductSummaryResponse;
import com.shoppingcart.product.dto.UpdateProductRequest;
import org.springframework.data.domain.Pageable;

public interface ProductService {

    ProductResponse createProduct(CreateProductRequest request);

    ProductResponse getProduct(Long productId);

    ProductResponse updateProduct(Long productId, UpdateProductRequest request);

    void deactivateProduct(Long productId, Integer expectedVersion);

    PageResponse<ProductSummaryResponse> findAll(ProductFilter filter, Pageable pageable);
}
