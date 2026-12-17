package com.shoppingcart.product.controller;

import com.shoppingcart.product.dto.CategoryResponse;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void getCategoryExistingReturns200() throws Exception {
        when(categoryService.getCategory(1L))
                .thenReturn(CategoryResponse.builder()
                        .id(1L).name("Electronics").slug("electronics").active(1).build());

        mockMvc.perform(get("/api/v1/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.slug").value("electronics"));
    }

    @Test
    void getActiveCategoriesReturnsPagedResponse() throws Exception {
        PageResponse<CategoryResponse> response = PageResponse.<CategoryResponse>builder()
                .content(List.of(CategoryResponse.builder()
                        .id(1L).name("Electronics").slug("electronics").active(1).build()))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .sort(List.of())
                .build();
        when(categoryService.getActiveCategories(any(Pageable.class))).thenReturn(response);

        mockMvc.perform(get("/api/v1/categories").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Electronics"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
