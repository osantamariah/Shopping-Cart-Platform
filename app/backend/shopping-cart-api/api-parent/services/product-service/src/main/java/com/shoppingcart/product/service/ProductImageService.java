package com.shoppingcart.product.service;

import com.shoppingcart.product.dto.ProductImageRequest;
import com.shoppingcart.product.dto.ProductImageResponse;

import java.util.List;

public interface ProductImageService {

    List<ProductImageResponse> getProductImages(Long productId);

    ProductImageResponse addProductImage(
            Long productId,
            Integer expectedProductVersion,
            ProductImageRequest request);

    ProductImageResponse updateProductImage(
            Long productId,
            Long imageId,
            Integer expectedProductVersion,
            ProductImageRequest request);

    void deleteProductImage(Long productId, Long imageId, Integer expectedProductVersion);
}
