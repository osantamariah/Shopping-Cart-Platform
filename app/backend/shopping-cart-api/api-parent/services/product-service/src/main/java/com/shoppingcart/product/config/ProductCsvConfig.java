package com.shoppingcart.product.config;

import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.shared.ColumnMapping;
import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.imports.validation.ImportValidator;
import com.shoppingcart.importexport.imports.validation.ValidationRule;
import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
import com.shoppingcart.product.entity.Product_;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import com.shoppingcart.product.exception.ResourceNotFoundException;
import com.shoppingcart.product.repository.CategoryRepository;
import com.shoppingcart.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class ProductCsvConfig implements EntityImportConfig, EntityExportConfig<Product> {

    private static final String HEADER_PRODUCT_NAME = "Product Name";
    private static final String HEADER_CATEGORY = "Category";
    private static final String HEADER_DESCRIPTION = "Description";
    private static final String HEADER_PRICE = "Price";
    private static final String HEADER_CURRENCY = "Currency";
    private static final String HEADER_STATUS = "Status";

    private static final String FIELD_NAME = "name";
    private static final String FIELD_CATEGORY_SLUG = "categorySlug";
    private static final String FIELD_CATEGORY_ID = "categoryId";
    private static final String FIELD_DESCRIPTION = "description";
    private static final String FIELD_CATEGORY = "category";
    private static final String FIELD_PRICE = "price";
    private static final String FIELD_CURRENCY = "currency";
    private static final String FIELD_STATUS = "status";

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public String getEntityName() {
        return "product";
    }

    @Override
    public List<ColumnMapping> getColumnMappings() {
        return List.of(
                ColumnMapping.simple(HEADER_PRODUCT_NAME, FIELD_NAME, true),
                ColumnMapping.simple(HEADER_CATEGORY, FIELD_CATEGORY_SLUG, true),
                ColumnMapping.withParser(HEADER_DESCRIPTION, FIELD_DESCRIPTION, false, value -> value),
                ColumnMapping.withParser(HEADER_PRICE, FIELD_PRICE, true, BigDecimal::new),
                ColumnMapping.simple(HEADER_CURRENCY, FIELD_CURRENCY, true),
                ColumnMapping.simple(HEADER_STATUS, FIELD_STATUS, true)
        );
    }

    @Override
    public String getUniqueKey() {
        return Product_.NAME;
    }

    @Override
    public Map<String, Object> resolveReferences(Map<String, Object> rowData) {
        String categorySlug = (String) rowData.get(FIELD_CATEGORY_SLUG);
        Category category = categoryRepository.findBySlug(categorySlug)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + categorySlug));
        rowData.put(FIELD_CATEGORY_ID, category.getId());
        rowData.remove(FIELD_CATEGORY_SLUG);
        return rowData;
    }

    @Override
    public List<ValidationRule<?>> getValidationRules() {
        return List.of(
                ImportValidator.rule()
                        .field(FIELD_NAME)
                        .notBlank("Product name is required")
                        .build(),
                ImportValidator.rule()
                        .field(FIELD_CATEGORY_SLUG)
                        .notBlank("Category is required")
                        .build(),
                ImportValidator.rule()
                        .field(FIELD_PRICE)
                        .predicate(v -> v != null && ((BigDecimal) v).compareTo(BigDecimal.ZERO) >= 0)
                        .message("Price must be >= 0")
                        .build(),
                ImportValidator.rule()
                        .field(FIELD_CURRENCY)
                        .pattern("[A-Z]{3}", "Currency must be a 3-letter uppercase code")
                        .build(),
                ImportValidator.rule()
                        .field(FIELD_STATUS)
                        .predicate(Objects::nonNull)
                        .message("Status is required")
                        .build()
        );
    }

    @Override
    public void upsert(Map<String, Object> resolvedData) {
        String name = (String) resolvedData.get(FIELD_NAME);
        Long categoryId = (Long) resolvedData.get(FIELD_CATEGORY_ID);

        productRepository.findByName(name)
                .ifPresentOrElse(
                        existing -> {
                            existing.setCategory(categoryRepository.getReferenceById(categoryId));
                            existing.setDescription((String) resolvedData.get(FIELD_DESCRIPTION));
                            existing.setPrice((BigDecimal) resolvedData.get(FIELD_PRICE));
                            existing.setCurrency((String) resolvedData.get(FIELD_CURRENCY));
                            existing.setStatus((PRODUCT_STATUS) resolvedData.get(FIELD_STATUS));
                            productRepository.saveAndFlush(existing);
                        },
                        () -> {
                            Category category = categoryRepository.getReferenceById(categoryId);
                            Product product = new Product();
                            product.setName(name);
                            product.setCategory(category);
                            product.setDescription((String) resolvedData.get(FIELD_DESCRIPTION));
                            product.setPrice((BigDecimal) resolvedData.get(FIELD_PRICE));
                            product.setCurrency((String) resolvedData.get(FIELD_CURRENCY));
                            product.setStatus((PRODUCT_STATUS) resolvedData.get(FIELD_STATUS));
                            productRepository.saveAndFlush(product);
                        }
                );
    }

    @Override
    public Map<String, Object> toExportMap(Product entity) {
        return Map.of(
                FIELD_NAME, entity.getName(),
                FIELD_CATEGORY, entity.getCategory().getName(),
                FIELD_DESCRIPTION, entity.getDescription(),
                FIELD_PRICE, entity.getPrice(),
                FIELD_CURRENCY, entity.getCurrency(),
                FIELD_STATUS, entity.getStatus().name()
        );
    }

    @Override
    public Map<String, Object> toExportMapRaw(Object entity) {
        if (entity instanceof Product product) {
            return toExportMap(product);
        }
        throw new IllegalArgumentException("Expected Product entity");
    }

    @Override
    public Stream<Product> getEntities(ExportOptions options) {
        return productRepository.findAllStream(PageRequest.of(0, options.pageSize()));
    }
}
