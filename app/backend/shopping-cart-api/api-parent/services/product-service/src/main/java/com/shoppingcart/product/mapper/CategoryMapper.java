package com.shoppingcart.product.mapper;

import com.shoppingcart.product.dto.CategoryResponse;
import com.shoppingcart.product.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toResponse(Category category);
}
