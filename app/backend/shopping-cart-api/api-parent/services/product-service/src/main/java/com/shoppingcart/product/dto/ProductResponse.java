package com.shoppingcart.product.dto;

import com.shoppingcart.product.enums.PRODUCT_STATUS;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private String sku;
    private String name;
    private String description;
    private CategoryResponse category;
    private BigDecimal price;
    private String currency;
    private PRODUCT_STATUS status;
    private Integer version;
    private List<ProductImageResponse> images;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
