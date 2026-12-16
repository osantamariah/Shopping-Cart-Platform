package com.shoppingcart.importexport.exports.api;

import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import java.io.OutputStream;
import java.util.Set;

/**
 * Service for exporting entities to CSV/JSONL files.
 * Supports streaming export for large datasets.
 */
public interface ExportService {
    /**
     * Exports entities to the output stream.
     *
     * @param output the output stream to write to
     * @param config the entity export configuration
     * @param options export options
     * @return ExportResult with export statistics
     */
    ExportResult export(OutputStream output, EntityExportConfig<?> config, ExportOptions options);

    /**
     * Returns the set of supported export formats.
     *
     * @return set of supported ExportFormat values
     */
    Set<ExportFormat> getSupportedFormats();
}
