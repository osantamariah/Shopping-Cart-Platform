package com.shoppingcart.product.service;

import com.shoppingcart.product.dto.CategoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CategoryService {

    CategoryResponse getCategory(Long categoryId);

    Page<CategoryResponse> getActiveCategories(Pageable pageable);
}
