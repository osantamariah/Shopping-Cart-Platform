package com.shoppingcart.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor
public class ProductImageResponse {

    private Long id;
    private String imageUrl;
    private String publicId;
    private String altText;
    private Integer displayOrder;
    private Integer isPrimary;
    private LocalDateTime createdAt;
}
