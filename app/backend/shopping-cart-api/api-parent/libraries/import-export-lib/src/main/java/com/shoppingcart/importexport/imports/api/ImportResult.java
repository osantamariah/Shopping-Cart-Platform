package com.shoppingcart.importexport.imports.api;

import java.util.List;
import java.util.Map;

/**
 * Result of an import validation or import operation.
 *
 * @param valid              whether the import is valid (no errors)
 * @param totalRows          total rows processed
 * @param validRows          rows that passed validation
 * @param errorRows          rows with errors
 * @param errors             list of import errors
 * @param preview            preview of parsed data (only for validation)
 * @param detectedDelimiter  the delimiter that was detected/used
 * @param encoding           the encoding that was used
 */
public record ImportResult(
        boolean valid,
        int totalRows,
        int validRows,
        int errorRows,
        List<ImportError> errors,
        List<Map<String, Object>> preview,
        String detectedDelimiter,
        String encoding
) {
    /**
     * Creates a successful import result.
     *
     * @param totalRows         total rows processed
     * @param validRows         valid rows count
     * @param preview           preview data
     * @param detectedDelimiter detected delimiter
     * @param encoding          encoding used
     * @return successful ImportResult
     */
    public static ImportResult valid(int totalRows, int validRows, List<Map<String, Object>> preview,
                                     String detectedDelimiter, String encoding) {
        return new ImportResult(true, totalRows, validRows, 0, List.of(), preview, detectedDelimiter, encoding);
    }

    /**
     * Creates a failed import result.
     *
     * @param totalRows         total rows processed
     * @param validRows         valid rows count
     * @param errors            list of errors
     * @param detectedDelimiter detected delimiter
     * @param encoding          encoding used
     * @return failed ImportResult
     */
    public static ImportResult invalid(int totalRows, int validRows, List<ImportError> errors,
                                       String detectedDelimiter, String encoding) {
        return new ImportResult(false, totalRows, validRows, errors.size(), errors, List.of(), detectedDelimiter, encoding);
    }

    /**
     * Creates an empty import result.
     *
     * @param detectedDelimiter detected delimiter
     * @param encoding          encoding used
     * @return empty ImportResult
     */
    public static ImportResult empty(String detectedDelimiter, String encoding) {
        return new ImportResult(true, 0, 0, 0, List.of(), List.of(), detectedDelimiter, encoding);
    }

    /**
     * Represents a single import error.
     *
     * @param row      the row number (1-based)
     * @param field    the field name with error
     * @param message  the error message
     * @param rawValue the raw value that caused the error
     */
    public record ImportError(
            int row,
            String field,
            String message,
            String rawValue
    ) {}
}