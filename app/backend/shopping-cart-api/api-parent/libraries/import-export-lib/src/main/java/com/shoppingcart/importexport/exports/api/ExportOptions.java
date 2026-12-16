package com.shoppingcart.importexport.exports.api;

import com.shoppingcart.importexport.shared.CsvDelimiter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Configuration options for export operations.
 *
 * @param format        the export format (CSV or JSONL)
 * @param delimiter     the CSV delimiter
 * @param encoding      the character encoding (default UTF-8)
 * @param withBom       whether to include BOM in UTF-8 encoding
 * @param includeHeader whether to include header row in CSV (default true)
 * @param pageSize      page size for batch fetching (default 500)
 */
public record ExportOptions(
        ExportFormat format,
        CsvDelimiter delimiter,
        Charset encoding,
        boolean withBom,
        boolean includeHeader,
        int pageSize
) {
    public static final int DEFAULT_PAGE_SIZE = 500;

    /**
     * Returns default export options.
     *
     * @return default ExportOptions
     */
    public static ExportOptions defaults() {
        return new ExportOptions(
                ExportFormat.CSV,
                CsvDelimiter.COMMA,
                StandardCharsets.UTF_8,
                false,
                true,
                DEFAULT_PAGE_SIZE
        );
    }

    /**
     * Creates a new builder for ExportOptions.
     *
     * @return a new Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for ExportOptions.
     */
    public static class Builder {
        private ExportFormat format = ExportFormat.CSV;
        private CsvDelimiter delimiter = CsvDelimiter.COMMA;
        private Charset encoding = StandardCharsets.UTF_8;
        private boolean withBom = false;
        private boolean includeHeader = true;
        private int pageSize = DEFAULT_PAGE_SIZE;

        public Builder format(ExportFormat format) {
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

        public Builder includeHeader(boolean includeHeader) {
            this.includeHeader = includeHeader;
            return this;
        }

        public Builder pageSize(int pageSize) {
            this.pageSize = pageSize;
            return this;
        }

        public ExportOptions build() {
            return new ExportOptions(format, delimiter, encoding, withBom, includeHeader, pageSize);
        }
    }
}
