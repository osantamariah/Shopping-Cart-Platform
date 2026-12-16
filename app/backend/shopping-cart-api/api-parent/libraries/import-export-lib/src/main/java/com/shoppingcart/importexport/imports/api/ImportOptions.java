package com.shoppingcart.importexport.imports.api;

import com.shoppingcart.importexport.shared.CsvDelimiter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Configuration options for import operations.
 *
 * @param format       the import format (CSV or JSONL)
 * @param delimiter    the CSV delimiter (auto-detected if null)
 * @param encoding     the character encoding (default UTF-8)
 * @param withBom      whether to include BOM in UTF-8 encoding
 * @param maxRows      maximum rows to process (default 50000)
 * @param atomic       whether to run import in a single transaction (default false)
 * @param validateOnly whether to only validate without persisting (default false)
 */
public record ImportOptions(
        ImportFormat format,
        CsvDelimiter delimiter,
        Charset encoding,
        boolean withBom,
        int maxRows,
        boolean atomic,
        boolean validateOnly
) {
    public static final int DEFAULT_MAX_ROWS = 50000;

    /**
     * Returns default import options.
     *
     * @return default ImportOptions
     */
    public static ImportOptions defaults() {
        return new ImportOptions(
                ImportFormat.CSV,
                CsvDelimiter.COMMA,
                StandardCharsets.UTF_8,
                false,
                DEFAULT_MAX_ROWS,
                false,
                false
        );
    }

    /**
     * Creates a new builder for ImportOptions.
     *
     * @return a new Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for ImportOptions.
     */
    public static class Builder {
        private ImportFormat format = ImportFormat.CSV;
        private CsvDelimiter delimiter = CsvDelimiter.COMMA;
        private Charset encoding = StandardCharsets.UTF_8;
        private boolean withBom = false;
        private int maxRows = DEFAULT_MAX_ROWS;
        private boolean atomic = false;
        private boolean validateOnly = false;

        public Builder format(ImportFormat format) {
            this.format = format;
            return this;
        }

        public Builder delimiter(CsvDelimiter delimiter) {
            this.delimiter = delimiter;
            return this;
        }

        public Builder encoding(Charset encoding) {
            this.encoding = encoding;
            return this;
        }

        public Builder withBom(boolean withBom) {
            this.withBom = withBom;
            return this;
        }

        public Builder maxRows(int maxRows) {
            this.maxRows = maxRows;
            return this;
        }

        public Builder atomic(boolean atomic) {
            this.atomic = atomic;
            return this;
        }

        public Builder validateOnly(boolean validateOnly) {
            this.validateOnly = validateOnly;
            return this;
        }

        public ImportOptions build() {
            return new ImportOptions(format, delimiter, encoding, withBom, maxRows, atomic, validateOnly);
        }
    }
}