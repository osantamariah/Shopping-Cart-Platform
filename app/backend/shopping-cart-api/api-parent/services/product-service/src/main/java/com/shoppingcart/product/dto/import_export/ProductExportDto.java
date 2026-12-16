package com.shoppingcart.product.dto.import_export;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductExportDto {

    private String name;
    private String category;
    private String description;
    private BigDecimal price;
    private String currency;
    private String status;
}