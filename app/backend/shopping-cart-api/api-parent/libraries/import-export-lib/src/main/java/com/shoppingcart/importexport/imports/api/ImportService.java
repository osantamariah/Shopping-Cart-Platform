package com.shoppingcart.importexport.imports.api;

import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import java.io.InputStream;
import java.util.Set;

/**
 * Service for importing entities from CSV/JSONL files.
 * Supports two-phase import: validate first, then commit.
 */
public interface ImportService {
    /**
     * Validates an import file without persisting data.
     * Returns a preview of parsed rows and any validation errors.
     *
     * @param input   the input stream of the import file
     * @param config  the entity import configuration
     * @param options import options (must have validateOnly=true)
     * @return ImportResult with preview and/or errors
     */
    ImportResult validate(InputStream input, EntityImportConfig config, ImportOptions options);

    /**
     * Imports data from a file, persisting valid rows.
     * Re-parses the file (not using preview from validation phase).
     *
     * @param input   the input stream of the import file
     * @param config  the entity import configuration
     * @param options import options
     * @return ImportResult with import statistics
     */
    ImportResult importData(InputStream input, EntityImportConfig config, ImportOptions options);

    /**
     * Returns the set of supported import formats.
     *
     * @return set of supported ImportFormat values
     */
    Set<ImportFormat> getSupportedFormats();
}