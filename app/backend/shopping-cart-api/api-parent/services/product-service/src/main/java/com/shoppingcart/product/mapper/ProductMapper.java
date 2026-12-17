package com.shoppingcart.product.mapper;

import com.shoppingcart.product.dto.CreateProductRequest;
import com.shoppingcart.product.dto.ProductResponse;
import com.shoppingcart.product.dto.ProductSummaryResponse;
import com.shoppingcart.product.dto.UpdateProductRequest;
import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(
        componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {CategoryMapper.class, ProductImageMapper.class}
)
public interface ProductMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "sku", source = "request.sku")
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "description", source = "request.description")
    @Mapping(target = "price", source = "request.price")
    @Mapping(target = "currency", source = "request.currency")
    @Mapping(target = "status", source = "request.status")
    Product toEntity(CreateProductRequest request, Category category);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "sku", source = "request.sku")
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "description", source = "request.description")
    @Mapping(target = "price", source = "request.price")
    @Mapping(target = "currency", source = "request.currency")
    @Mapping(target = "status", source = "request.status")
    void updateEntity(UpdateProductRequest request, @MappingTarget Product product, Category category);

    ProductResponse toResponse(Product product);

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    ProductSummaryResponse toSummary(Product product);
}
