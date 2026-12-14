package com.shoppingcart.product.repository.specification;

import com.shoppingcart.product.dto.ProductFilter;
import com.shoppingcart.product.entity.Category_;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.Product_;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ProductSpecification {

    private static final char LIKE_ESCAPE = '\\';

    private ProductSpecification() {
    }

    public static Specification<Product> fromFilter(ProductFilter filter) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter == null) {
                return criteriaBuilder.conjunction();
            }

            if (filter.name() != null && !filter.name().isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get(Product_.name)),
                        containsPattern(filter.name()),
                        LIKE_ESCAPE));
            }

            if (filter.sku() != null && !filter.sku().isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get(Product_.sku)),
                        containsPattern(filter.sku()),
                        LIKE_ESCAPE));
            }

            if (filter.categoryId() != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get(Product_.category).get(Category_.id),
                        filter.categoryId()));
            }

            if (filter.status() != null) {
                predicates.add(criteriaBuilder.equal(root.get(Product_.status), filter.status()));
            }

            if (filter.minPrice() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get(Product_.price),
                        filter.minPrice()));
            }

            if (filter.maxPrice() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get(Product_.price),
                        filter.maxPrice()));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String containsPattern(String value) {
        String escaped = value.toLowerCase(Locale.ROOT)
                .replace(String.valueOf(LIKE_ESCAPE), String.valueOf(LIKE_ESCAPE) + LIKE_ESCAPE)
                .replace("%", LIKE_ESCAPE + "%")
                .replace("_", LIKE_ESCAPE + "_");
        return "%" + escaped + "%";
    }
}
