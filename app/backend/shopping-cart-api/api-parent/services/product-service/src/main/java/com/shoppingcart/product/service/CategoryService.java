package com.shoppingcart.product.service;

import com.shoppingcart.product.dto.CategoryResponse;
import com.shoppingcart.product.dto.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CategoryService {

    CategoryResponse getCategory(Long categoryId);

    PageResponse<CategoryResponse> getActiveCategories(Pageable pageable);
}
