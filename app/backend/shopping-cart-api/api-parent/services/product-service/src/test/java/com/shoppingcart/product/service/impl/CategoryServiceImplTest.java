package com.shoppingcart.product.service.impl;

import com.shoppingcart.product.dto.CategoryResponse;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.exception.ResourceNotFoundException;
import com.shoppingcart.product.mapper.CategoryMapper;
import com.shoppingcart.product.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    private Category category;
    private CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1L);
        category.setName("Electronics");
        category.setActive(1);

        categoryResponse = CategoryResponse.builder()
                .id(1L)
                .name("Electronics")
                .build();
    }

    @Test
    void getCategorySuccess() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryMapper.toResponse(category)).thenReturn(categoryResponse);

        CategoryResponse response = categoryService.getCategory(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Electronics", response.getName());
    }

    @Test
    void getCategoryNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> categoryService.getCategory(99L));
        assertTrue(ex.getMessage().contains("Category with id 99 not found"));

        verifyNoInteractions(categoryMapper);
    }

    @Test
    void getActiveCategoriesSuccess() {
        Page<Category> categoryPage = new PageImpl<>(List.of(category), PageRequest.of(0, 10), 1);
        when(categoryRepository.findByActive(eq(1), any(Pageable.class))).thenReturn(categoryPage);
        when(categoryMapper.toResponse(category)).thenReturn(categoryResponse);

        PageResponse<CategoryResponse> response = categoryService.getActiveCategories(PageRequest.of(0, 10));

        assertNotNull(response);
        assertEquals(1, response.getTotalElements());
    }

    @Test
    void getActiveCategoriesInvalidSortThrows() {
        Pageable pageable = PageRequest.of(0, 10, org.springframework.data.domain.Sort.by("badField"));

        assertThrows(com.shoppingcart.product.exception.InvalidRequestException.class,
                () -> categoryService.getActiveCategories(pageable));

        verifyNoInteractions(categoryRepository, categoryMapper);
    }
}
