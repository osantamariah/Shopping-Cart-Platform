package com.shoppingcart.product.dto;

import com.shoppingcart.product.enums.PRODUCT_STATUS;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class ProductSummaryResponse {

    private Long id;
    private String sku;
    private String name;
    private BigDecimal price;
    private String currency;
    private PRODUCT_STATUS status;
    private Long categoryId;
    private String categoryName;
}
