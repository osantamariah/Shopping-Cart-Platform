package com.shoppingcart.product.controller;

import com.shoppingcart.product.dto.ProductImageRequest;
import com.shoppingcart.product.dto.ProductImageResponse;
import com.shoppingcart.product.service.ProductImageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/products/{productId}/images")
@RequiredArgsConstructor
public class ProductImageController {

    private final ProductImageService productImageService;

    @GetMapping
    public ResponseEntity<List<ProductImageResponse>> getProductImages(@PathVariable Long productId) {
        return ResponseEntity.ok(productImageService.getProductImages(productId));
    }

    @PostMapping
    public ResponseEntity<ProductImageResponse> addProductImage(
            @PathVariable Long productId,
            @RequestParam Integer expectedProductVersion,
            @Valid @RequestBody ProductImageRequest request) {
        ProductImageResponse created = productImageService.addProductImage(
                productId, expectedProductVersion, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{imageId}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{imageId}")
    public ResponseEntity<ProductImageResponse> updateProductImage(
            @PathVariable Long productId,
            @PathVariable Long imageId,
            @RequestParam Integer expectedProductVersion,
            @Valid @RequestBody ProductImageRequest request) {
        return ResponseEntity.ok(productImageService.updateProductImage(
                productId, imageId, expectedProductVersion, request));
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> deleteProductImage(
            @PathVariable Long productId,
            @PathVariable Long imageId,
            @RequestParam Integer expectedProductVersion) {
        productImageService.deleteProductImage(productId, imageId, expectedProductVersion);
        return ResponseEntity.noContent().build();
    }
}
