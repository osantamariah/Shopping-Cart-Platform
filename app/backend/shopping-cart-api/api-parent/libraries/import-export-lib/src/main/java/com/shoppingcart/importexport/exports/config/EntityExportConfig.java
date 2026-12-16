package com.shoppingcart.importexport.exports.config;

import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.shared.ColumnMapping;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Configuration for exporting a specific entity type.
 * Defines column mappings and how to convert entities to export maps.
 *
 * @param <E> the entity type
 */
public interface EntityExportConfig<E> {
    /**
     * Returns the entity name (used for logging, filenames).
     *
     * @return the entity name
     */
    String getEntityName();

    /**
     * Returns the column mappings for this entity.
     *
     * @return list of ColumnMapping defining how entity fields map to export columns
     */
    List<ColumnMapping> getColumnMappings();

    /**
     * Converts an entity to a map for export.
     *
     * @param entity the entity to convert
     * @return map of column name -> value
     */
    Map<String, Object> toExportMap(E entity);

    /**
     * Converts a raw entity object to a map for export.
     * Used when entity type is not known at compile time.
     *
     * @param entity the entity object
     * @return map of column name -> value
     */
    Map<String, Object> toExportMapRaw(Object entity);

    /**
     * Returns a stream of entities to export.
     * Should support pagination for large datasets.
     *
     * <p>Streaming advantage: entities are fetched and written one page at a time
     * (controlled by {@link ExportOptions#pageSize()}), so the entire result set is never
     * materialized in memory. This allows exporting very large datasets with constant heap usage.</p>
     *
     * @param options export options (pageSize for batching)
     * @return stream of entities
     */
    Stream<E> getEntities(ExportOptions options);
}
