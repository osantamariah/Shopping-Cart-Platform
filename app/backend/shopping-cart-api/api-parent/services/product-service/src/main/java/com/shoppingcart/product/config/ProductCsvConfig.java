package com.shoppingcart.product.config;

import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.shared.ColumnMapping;
import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.imports.validation.ImportValidator;
import com.shoppingcart.importexport.imports.validation.ValidationRule;
import com.shoppingcart.product.entity.Category;
import com.shoppingcart.product.entity.Product;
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

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public String getEntityName() {
        return "product";
    }

    @Override
    public List<ColumnMapping> getColumnMappings() {
        return List.of(
                ColumnMapping.simple("Product Name", "name", true),
                ColumnMapping.simple("Category", "categorySlug", true),
                ColumnMapping.withParser("Description", "description", false, value -> value),
                ColumnMapping.withParser("Price", "price", true, BigDecimal::new),
                ColumnMapping.simple("Currency", "currency", true),
                ColumnMapping.simple("Status", "status", true)
        );
    }

    @Override
    public String getUniqueKey() {
        return "name";
    }

    @Override
    public Map<String, Object> resolveReferences(Map<String, Object> rowData) {
        String categorySlug = (String) rowData.get("categorySlug");
        Category category = categoryRepository.findBySlug(categorySlug)
                .orElseThrow(() -> new IllegalArgumentException("Category not found: " + categorySlug));
        rowData.put("categoryId", category.getId());
        rowData.remove("categorySlug");
        return rowData;
    }

    @Override
    public List<ValidationRule<?>> getValidationRules() {
        return List.of(
                ImportValidator.rule()
                        .field("name")
                        .notBlank("Product name is required")
                        .build(),
                ImportValidator.rule()
                        .field("categorySlug")
                        .notBlank("Category is required")
                        .build(),
                ImportValidator.rule()
                        .field("price")
                        .predicate(v -> v != null && ((BigDecimal) v).compareTo(BigDecimal.ZERO) >= 0)
                        .message("Price must be >= 0")
                        .build(),
                ImportValidator.rule()
                        .field("currency")
                        .pattern("[A-Z]{3}", "Currency must be a 3-letter uppercase code")
                        .build(),
                ImportValidator.rule()
                        .field("status")
                        .predicate(Objects::nonNull)
                        .message("Status is required")
                        .build()
        );
    }

    @Override
    public void upsert(Map<String, Object> resolvedData) {
        String name = (String) resolvedData.get("name");
        Long categoryId = (Long) resolvedData.get("categoryId");

        productRepository.findByName(name)
                .ifPresentOrElse(
                        existing -> {
                            existing.setCategory(categoryRepository.getReferenceById(categoryId));
                            existing.setDescription((String) resolvedData.get("description"));
                            existing.setPrice((BigDecimal) resolvedData.get("price"));
                            existing.setCurrency((String) resolvedData.get("currency"));
                            existing.setStatus((com.shoppingcart.product.enums.PRODUCT_STATUS) resolvedData.get("status"));
                            productRepository.saveAndFlush(existing);
                        },
                        () -> {
                            Category category = categoryRepository.getReferenceById(categoryId);
                            Product product = new Product();
                            product.setName(name);
                            product.setCategory(category);
                            product.setDescription((String) resolvedData.get("description"));
                            product.setPrice((BigDecimal) resolvedData.get("price"));
                            product.setCurrency((String) resolvedData.get("currency"));
                            product.setStatus((com.shoppingcart.product.enums.PRODUCT_STATUS) resolvedData.get("status"));
                            productRepository.saveAndFlush(product);
                        }
                );
    }

    @Override
    public Map<String, Object> toExportMap(Product entity) {
        return Map.of(
                "name", entity.getName(),
                "category", entity.getCategory().getName(),
                "description", entity.getDescription(),
                "price", entity.getPrice(),
                "currency", entity.getCurrency(),
                "status", entity.getStatus().name()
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