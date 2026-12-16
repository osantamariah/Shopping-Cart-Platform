package com.shoppingcart.product.util;

import com.shoppingcart.product.exception.InvalidRequestException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

public final class SortValidationUtils {

    private static final String PRODUCT_ID = "id";
    private static final String PRODUCT_SKU = "sku";
    private static final String PRODUCT_NAME = "name";
    private static final String PRODUCT_PRICE = "price";
    private static final String PRODUCT_CURRENCY = "currency";
    private static final String PRODUCT_STATUS = "status";
    private static final String PRODUCT_VERSION = "version";
    private static final String PRODUCT_CREATED_AT = "createdAt";
    private static final String PRODUCT_UPDATED_AT = "updatedAt";
    private static final String PRODUCT_CATEGORY_NAME = "category.name";

    private static final String CATEGORY_ID = "id";
    private static final String CATEGORY_NAME = "name";
    private static final String CATEGORY_SLUG = "slug";
    private static final String CATEGORY_ACTIVE = "active";
    private static final String CATEGORY_CREATED_AT = "createdAt";
    private static final String CATEGORY_UPDATED_AT = "updatedAt";

    public static final Set<String> PRODUCT_SORTABLE_PROPERTIES = Set.of(
            PRODUCT_ID, PRODUCT_SKU, PRODUCT_NAME, PRODUCT_PRICE, PRODUCT_CURRENCY,
            PRODUCT_STATUS, PRODUCT_VERSION, PRODUCT_CREATED_AT, PRODUCT_UPDATED_AT, PRODUCT_CATEGORY_NAME);

    public static final Set<String> CATEGORY_SORTABLE_PROPERTIES = Set.of(
            CATEGORY_ID, CATEGORY_NAME, CATEGORY_SLUG, CATEGORY_ACTIVE,
            CATEGORY_CREATED_AT, CATEGORY_UPDATED_AT);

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
