package com.shoppingcart.importexport.imports.config;

import com.shoppingcart.importexport.imports.validation.ValidationRule;
import com.shoppingcart.importexport.shared.ColumnMapping;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Configuration for importing a specific entity type.
 * Defines column mappings, validation rules, and upsert logic.
 *
 * <p>This interface intentionally does not use generics (e.g. {@code EntityImportConfig<T>}).
 * All row data flows through {@code Map<String, Object>}, so type information is erased at the
 * library boundary. The library is intentionally decoupled from any specific entity class or JPA
 * metamodel; concrete implementations cast values to their target types as needed.</p>
 */
public interface EntityImportConfig {
    /**
     * Returns the entity name (used for logging, error messages).
     *
     * @return the entity name
     */
    String getEntityName();

    /**
     * Returns the column mappings for this entity.
     *
     * @return list of ColumnMapping defining how file columns map to entity fields
     */
    List<ColumnMapping> getColumnMappings();

    /**
     * Returns the unique key field name for duplicate detection.
     *
     * @return the unique key field
     */
    String getUniqueKey();

    /**
     * Resolves reference fields (e.g., category slug -> category ID).
     *
     * @param rowData the parsed row data
     * @return resolved row data with references replaced
     */
    Map<String, Object> resolveReferences(Map<String, Object> rowData);

    /**
     * Returns validation rules for this entity.
     *
     * @return list of validation rules
     */
    List<ValidationRule<?>> getValidationRules();

    /**
     * Performs upsert (insert or update) of the resolved entity data.
     *
     * @param resolvedData the resolved row data
     */
    void upsert(Map<String, Object> resolvedData);

    /**
     * Returns a default parser for the given target type.
     *
     * @param targetType the target type
     * @param <T>        the target type parameter
     * @return a parser function
     */
    default <T> Function<String, T> getDefaultParser(Class<T> targetType) {
        return value -> targetType.cast(value);
    }
}