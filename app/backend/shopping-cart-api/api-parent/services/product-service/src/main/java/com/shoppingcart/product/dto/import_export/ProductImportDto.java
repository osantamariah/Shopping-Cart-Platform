package com.shoppingcart.product.dto.import_export;

import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class ProductImportDto {

    @NotBlank(message = "Product name is required.")
    @Size(max = 200, message = "Product name must not exceed 200 characters.")
    private String name;

    @NotBlank(message = "Category slug is required.")
    @Size(max = 120, message = "Category slug must not exceed 120 characters.")
    private String categorySlug;

    private String description;

    @NotNull(message = "Price is required.")
    @DecimalMin(value = "0.00", message = "Price must be greater than or equal to zero.")
    @Digits(integer = 10, fraction = 2, message = "Price must have at most 10 integer digits and 2 decimal places.")
    private BigDecimal price;

    @NotBlank(message = "Currency is required.")
    @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a 3-letter uppercase code.")
    private String currency;

    @NotNull(message = "Product status is required.")
    private PRODUCT_STATUS status;

    private Long categoryId;  // Resolved from categorySlug

    public Product toEntity(Category category) {
        Product product = new Product();
        product.setName(this.name);
        product.setCategory(category);
        product.setDescription(this.description);
        product.setPrice(this.price);
        product.setCurrency(this.currency);
        product.setStatus(this.status);
        return product;
    }
}