package com.shoppingcart.importexport.imports.api;

import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import com.shoppingcart.importexport.imports.validation.ImportValidator;
import com.shoppingcart.importexport.imports.validation.ValidationRule;
import com.shoppingcart.importexport.shared.ColumnMapping;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class TestEntityImportConfig implements EntityImportConfig {

    @Override
    public String getEntityName() {
        return "test";
    }

    @Override
    public List<ColumnMapping> getColumnMappings() {
        return List.of(
                ColumnMapping.simple("Name", "name", true),
                ColumnMapping.withParser("Price", "price", true, BigDecimal::new),
                ColumnMapping.simple("Status", "status", true)
        );
    }

    @Override
    public String getUniqueKey() {
        return "name";
    }

    @Override
    public Map<String, Object> resolveReferences(Map<String, Object> rowData) {
        return rowData;
    }

    @Override
    public List<ValidationRule<?>> getValidationRules() {
        return List.of(
                ImportValidator.rule()
                        .field("name")
                        .notBlank("Name is required")
                        .build(),
                ImportValidator.rule()
                        .field("price")
                        .predicate(v -> v != null && ((BigDecimal) v).compareTo(BigDecimal.ZERO) >= 0)
                        .message("Price must be >= 0")
                        .build()
        );
    }

    @Override
    public void upsert(Map<String, Object> resolvedData) {
        // No-op for tests
    }
}
