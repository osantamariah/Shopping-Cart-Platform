package com.shoppingcart.product.util;

import com.shoppingcart.product.exception.InvalidRequestException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

public final class SortValidationUtils {

    public static final Set<String> PRODUCT_SORTABLE_PROPERTIES = Set.of(
            "id", "sku", "name", "price", "currency", "status", "version",
            "createdAt", "updatedAt", "category.name");
    public static final Set<String> CATEGORY_SORTABLE_PROPERTIES = Set.of(
            "id", "name", "slug", "active", "createdAt", "updatedAt");

    private SortValidationUtils() {
    }

    public static List<String> findUnsupportedProperties(Sort sort, Set<String> sortableProperties) {
        return sort.stream()
                .map(Sort.Order::getProperty)
                .filter(property -> !sortableProperties.contains(property))
                .distinct()
                .sorted()
                .toList();
    }

    public static void validateSort(Pageable pageable, Set<String> sortableProperties) {
        List<String> unsupportedProperties = findUnsupportedProperties(
                pageable.getSort(), sortableProperties);
        if (!unsupportedProperties.isEmpty()) {
            throw new InvalidRequestException(
                    "Unsupported sort field(s) %s. Supported fields: %s."
                            .formatted(unsupportedProperties, sortableProperties.stream().sorted().toList()));
        }
    }
}
