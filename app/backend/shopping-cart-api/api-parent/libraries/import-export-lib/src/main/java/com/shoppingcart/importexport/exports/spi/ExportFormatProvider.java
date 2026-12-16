package com.shoppingcart.importexport.exports.spi;

import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportResult;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;

import java.io.OutputStream;
import java.util.Set;

/**
 * SPI for export format providers (CSV, JSONL, etc.).
 * Implementations are auto-discovered via Spring's ServiceLoader.
 */
public interface ExportFormatProvider {
    /**
     * Returns the format this provider handles.
     *
     * @return the ExportFormat
     */
    ExportFormat getFormat();

    /**
     * Returns supported file extensions for this format.
     *
     * @return set of file extensions (e.g., "csv", "jsonl")
     */
    Set<String> getSupportedExtensions();

    /**
     * Exports entities to the output stream.
     *
     * @param output the output stream
     * @param config the entity export configuration
     * @param options export options
     * @return ExportResult with export statistics
     */
    ExportResult export(OutputStream output, EntityExportConfig<?> config, ExportOptions options);
}
