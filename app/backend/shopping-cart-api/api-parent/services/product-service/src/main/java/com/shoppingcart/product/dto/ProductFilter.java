package com.shoppingcart.product.dto;

import com.shoppingcart.product.enums.PRODUCT_STATUS;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ProductFilter(
        @Size(max = 200, message = "Product name filter must not exceed 200 characters.") String name,
        @Size(max = 100, message = "SKU filter must not exceed 100 characters.") String sku,
        @Positive(message = "Category ID must be a positive number.") Long categoryId,
        PRODUCT_STATUS status,
        @DecimalMin(value = "0.00", message = "Minimum price must be greater than or equal to zero.")
        @Digits(integer = 10, fraction = 2, message = "Minimum price must have at most 10 integer digits and 2 decimal places.")
        BigDecimal minPrice,
        @DecimalMin(value = "0.00", message = "Maximum price must be greater than or equal to zero.")
        @Digits(integer = 10, fraction = 2, message = "Maximum price must have at most 10 integer digits and 2 decimal places.")
        BigDecimal maxPrice
) {

    @AssertTrue(message = "Minimum price must be less than or equal to maximum price.")
    public boolean isPriceRangeValid() {
        return minPrice == null || maxPrice == null || minPrice.compareTo(maxPrice) <= 0;
    }
}
