package com.shoppingcart.importexport.imports.spi;

import com.shoppingcart.importexport.imports.api.ImportFormat;
import com.shoppingcart.importexport.imports.api.ImportOptions;
import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.imports.config.EntityImportConfig;

import java.io.InputStream;
import java.util.Set;

/**
 * SPI for import format providers (CSV, JSONL, etc.).
 * Implementations are auto-discovered via Spring's ServiceLoader.
 */
public interface ImportFormatProvider {
    /**
     * Returns the format this provider handles.
     *
     * @return the ImportFormat
     */
    ImportFormat getFormat();

    /**
     * Returns supported file extensions for this format.
     *
     * @return set of file extensions (e.g., "csv", "tsv")
     */
    Set<String> getSupportedExtensions();

    /**
     * Parses and validates the input stream.
     *
     * @param input   the input stream
     * @param config  the entity import configuration
     * @param options import options
     * @return ImportResult with validation results
     */
    ImportResult parseAndValidate(InputStream input, EntityImportConfig config, ImportOptions options);

    /**
     * Parses and imports the input stream.
     *
     * @param input   the input stream
     * @param config  the entity import configuration
     * @param options import options
     * @return ImportResult with import statistics
     */
    ImportResult parseAndImport(InputStream input, EntityImportConfig config, ImportOptions options);
}