package com.shoppingcart.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductImageRequest {

    @NotBlank(message = "Image URL is required.")
    @Size(max = 1000, message = "Image URL must not exceed 1000 characters.")
    private String imageUrl;

    @Size(max = 255, message = "Image alt text must not exceed 255 characters.")
    private String altText;

    @NotNull(message = "Image display order is required.")
    @Min(value = 1, message = "Image display order must be at least 1.")
    @Max(value = 99999, message = "Image display order must not exceed 99999.")
    @Builder.Default
    private Integer displayOrder = 1;

    @NotNull(message = "Primary image flag is required.")
    @Min(value = 0, message = "Primary image flag must be 0 or 1.")
    @Max(value = 1, message = "Primary image flag must be 0 or 1.")
    @Builder.Default
    private Integer isPrimary = 0;

    private String publicId;
}
