package com.shoppingcart.product.dto;

import com.shoppingcart.product.enums.PRODUCT_STATUS;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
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
public class UpdateProductRequest {

    @NotBlank(message = "SKU is required.")
    @Size(max = 100, message = "SKU must not exceed 100 characters.")
    private String sku;

    @NotBlank(message = "Product name is required.")
    @Size(max = 200, message = "Product name must not exceed 200 characters.")
    private String name;

    private String description;

    @NotNull(message = "Category ID is required.")
    @Positive(message = "Category ID must be a positive number.")
    private Long categoryId;

    @NotNull(message = "Price is required.")
    @DecimalMin(value = "0.00", message = "Price must be greater than or equal to zero.")
    @Digits(integer = 10, fraction = 2, message = "Price must have at most 10 integer digits and 2 decimal places.")
    private BigDecimal price;

    @NotBlank(message = "Currency is required.")
    @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a 3-letter uppercase code.")
    private String currency;

    @NotNull(message = "Product status is required.")
    private PRODUCT_STATUS status;

    @NotNull(message = "Product version is required.")
    @PositiveOrZero(message = "Product version must be zero or greater.")
    private Integer version;
}
