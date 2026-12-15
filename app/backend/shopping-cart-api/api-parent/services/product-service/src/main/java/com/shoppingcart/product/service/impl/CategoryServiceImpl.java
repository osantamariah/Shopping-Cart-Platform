package com.shoppingcart.product.service.impl;

import com.shoppingcart.product.dto.CategoryResponse;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.exception.ResourceNotFoundException;
import com.shoppingcart.product.mapper.CategoryMapper;
import com.shoppingcart.product.repository.CategoryRepository;
import com.shoppingcart.product.service.CategoryService;
import com.shoppingcart.product.util.SortValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .map(categoryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category with id %s not found".formatted(categoryId)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> getActiveCategories(Pageable pageable) {
        SortValidationUtils.validateSort(pageable, SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES);
        Page<CategoryResponse> categories = categoryRepository.findByActive(1, pageable)
                .map(categoryMapper::toResponse);
        return PageResponse.from(categories);
    }
}
