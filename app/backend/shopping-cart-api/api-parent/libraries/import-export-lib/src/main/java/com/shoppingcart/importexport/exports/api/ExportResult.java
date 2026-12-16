package com.shoppingcart.importexport.exports.api;

import com.shoppingcart.importexport.shared.CsvDelimiter;

/**
 * Result of an export operation.
 *
 * @param totalRows    total rows in the dataset
 * @param exportedRows rows actually exported
 * @param format       the export format name
 * @param delimiter    the delimiter used (for CSV)
 * @param encoding     the encoding used
 */
public record ExportResult(
        long totalRows,
        long exportedRows,
        String format,
        String delimiter,
        String encoding
) {
    /**
     * Creates an ExportResult from format and delimiter enums.
     *
     * @param totalRows    total rows
     * @param exportedRows exported rows
     * @param format       the export format
     * @param delimiter    the CSV delimiter
     * @param encoding     the encoding
     * @return ExportResult
     */
    public static ExportResult of(long totalRows, long exportedRows, ExportFormat format, CsvDelimiter delimiter, String encoding) {
        return new ExportResult(totalRows, exportedRows, format.name(), delimiter.name(), encoding);
    }

    /**
     * Creates an ExportResult from format and delimiter string.
     *
     * @param totalRows    total rows
     * @param exportedRows exported rows
     * @param format       the export format
     * @param delimiter    the delimiter string
     * @param encoding     the encoding
     * @return ExportResult
     */
    public static ExportResult of(long totalRows, long exportedRows, ExportFormat format, String delimiter, String encoding) {
        return new ExportResult(totalRows, exportedRows, format.name(), delimiter, encoding);
    }
}
