package com.shoppingcart.product.mapper;

import com.shoppingcart.product.dto.CategoryResponse;
import com.shoppingcart.product.entity.Category;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface CategoryMapper {

    CategoryResponse toResponse(Category category);
}
