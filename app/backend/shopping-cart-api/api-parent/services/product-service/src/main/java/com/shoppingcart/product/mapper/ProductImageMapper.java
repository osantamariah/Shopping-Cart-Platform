package com.shoppingcart.product.mapper;

import com.shoppingcart.product.dto.ProductImageRequest;
import com.shoppingcart.product.dto.ProductImageResponse;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.ProductImage;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface ProductImageMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", source = "product")
    @Mapping(target = "createdAt", ignore = true)
    ProductImage toEntity(ProductImageRequest request, Product product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void updateEntity(ProductImageRequest request, @MappingTarget ProductImage productImage);

    @Mapping(target = "publicId", source = "productImage.publicId")
    ProductImageResponse toResponse(ProductImage productImage);
}
