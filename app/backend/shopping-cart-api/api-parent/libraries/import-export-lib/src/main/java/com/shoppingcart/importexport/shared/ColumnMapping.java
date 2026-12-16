package com.shoppingcart.importexport.shared;

import java.util.function.Function;

/**
 * Maps a CSV/JSONL column to an entity field with optional parsing and formatting.
 *
 * @param header     the column header in the import/export file
 * @param fieldPath  the field path in the entity (supports nested paths via dot notation)
 * @param required   whether this column is required during import
 * @param parser     function to parse string input to the field type
 * @param formatter  function to format the field value for export
 */
public record ColumnMapping(
        String header,
        String fieldPath,
        boolean required,
        Function<String, Object> parser,
        Function<Object, String> formatter
) {
    /**
     * Creates a simple mapping with identity parser and default formatter.
     *
     * @param header    the column header
     * @param fieldPath the field path
     * @param required  whether the column is required
     * @return a new ColumnMapping
     */
    public static ColumnMapping simple(String header, String fieldPath, boolean required) {
        return new ColumnMapping(
                header,
                fieldPath,
                required,
                value -> value,
                value -> value == null ? "" : value.toString()
        );
    }

    /**
     * Creates a mapping with a custom parser.
     *
     * @param header    the column header
     * @param fieldPath the field path
     * @param required  whether the column is required
     * @param parser    the parser function
     * @return a new ColumnMapping
     */
    public static ColumnMapping withParser(String header, String fieldPath, boolean required,
                                           Function<String, Object> parser) {
        return new ColumnMapping(
                header,
                fieldPath,
                required,
                parser,
                value -> value == null ? "" : value.toString()
        );
    }

    /**
     * Creates a mapping with a custom formatter.
     *
     * @param header     the column header
     * @param fieldPath  the field path
     * @param required   whether the column is required
     * @param formatter  the formatter function
     * @return a new ColumnMapping
     */
    public static ColumnMapping withFormatter(String header, String fieldPath, boolean required,
                                              Function<Object, String> formatter) {
        return new ColumnMapping(
                header,
                fieldPath,
                required,
                value -> value,
                formatter
        );
    }

    /**
     * Creates a mapping with both custom parser and formatter.
     *
     * @param header     the column header
     * @param fieldPath  the field path
     * @param required   whether the column is required
     * @param parser     the parser function
     * @param formatter  the formatter function
     * @return a new ColumnMapping
     */
    public static ColumnMapping full(String header, String fieldPath, boolean required,
                                     Function<String, Object> parser,
                                     Function<Object, String> formatter) {
        return new ColumnMapping(header, fieldPath, required, parser, formatter);
    }
}