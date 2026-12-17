package com.shoppingcart.product.util;

import com.shoppingcart.product.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SortValidationUtilsTest {

    @Test
    void findUnsupportedPropertiesEmptySortReturnsEmptyList() {
        Sort sort = Sort.unsorted();
        List<String> result = SortValidationUtils.findUnsupportedProperties(
                sort, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES);
        assertTrue(result.isEmpty());
    }

    @Test
    void findUnsupportedPropertiesAllSupportedReturnsEmptyList() {
        Sort sort = Sort.by("name", "price", "createdAt");
        List<String> result = SortValidationUtils.findUnsupportedProperties(
                sort, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES);
        assertTrue(result.isEmpty());
    }

    @Test
    void findUnsupportedPropertiesWithUnsupportedFieldsReturnsSortedList() {
        Sort sort = Sort.by("name", "invalidField", "anotherBadField", "price");
        List<String> result = SortValidationUtils.findUnsupportedProperties(
                sort, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES);
        assertEquals(List.of("anotherBadField", "invalidField"), result);
    }

    @Test
    void findUnsupportedPropertiesCategoryAllSupportedReturnsEmptyList() {
        Sort sort = Sort.by("name", "slug", "active");
        List<String> result = SortValidationUtils.findUnsupportedProperties(
                sort, SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES);
        assertTrue(result.isEmpty());
    }

    @Test
    void validateSortAllSupportedDoesNotThrow() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("name", "price"));
        assertDoesNotThrow(() -> SortValidationUtils.validateSort(
                pageable, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES));
    }

    @Test
    void validateSortWithUnsupportedFieldThrowsInvalidRequestException() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("invalidField"));
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> SortValidationUtils.validateSort(
                        pageable, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES));
        assertTrue(ex.getMessage().contains("invalidField"));
    }

    @Test
    void validateSortCategoryWithUnsupportedFieldThrows() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("badField"));
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> SortValidationUtils.validateSort(
                        pageable, SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES));
        assertTrue(ex.getMessage().contains("badField"));
    }

    @Test
    void validateSortNullSortDoesNotThrow() {
        Pageable pageable = PageRequest.of(0, 10);
        assertDoesNotThrow(() -> SortValidationUtils.validateSort(
                pageable, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES));
    }

    @Test
    void productSortablePropertiesContainsExpectedFields() {
        assertTrue(SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES.contains("id"));
        assertTrue(SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES.contains("sku"));
        assertTrue(SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES.contains("name"));
        assertTrue(SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES.contains("price"));
        assertTrue(SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES.contains("category.name"));
        assertEquals(10, SortValidationUtils.PRODUCT_SORTABLE_PROPERTIES.size());
    }

    @Test
    void categorySortablePropertiesContainsExpectedFields() {
        assertTrue(SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES.contains("id"));
        assertTrue(SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES.contains("name"));
        assertTrue(SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES.contains("slug"));
        assertTrue(SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES.contains("active"));
        assertEquals(6, SortValidationUtils.CATEGORY_SORTABLE_PROPERTIES.size());
    }
}
