package com.shoppingcart.product.mapper;

import com.shoppingcart.product.dto.ProductImageRequest;
import com.shoppingcart.product.dto.ProductImageResponse;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.ProductImage;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductImageMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", source = "product")
    @Mapping(target = "createdAt", ignore = true)
    ProductImage toEntity(ProductImageRequest request, Product product);

    ProductImageResponse toResponse(ProductImage productImage);
}
