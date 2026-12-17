package com.shoppingcart.importexport.exports.api;

import com.shoppingcart.importexport.shared.CsvDelimiter;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ExportOptionsTest {

    @Test
    void defaultsReturnsExpectedValues() {
        ExportOptions options = ExportOptions.defaults();
        assertEquals(ExportFormat.CSV, options.format());
        assertEquals(CsvDelimiter.COMMA, options.delimiter());
        assertEquals(StandardCharsets.UTF_8, options.encoding());
        assertFalse(options.withBom());
        assertTrue(options.includeHeader());
        assertEquals(ExportOptions.DEFAULT_PAGE_SIZE, options.pageSize());
    }

    @Test
    void builderAllSettersReturnThis() {
        ExportOptions.Builder builder = ExportOptions.builder();
        assertSame(builder, builder.format(ExportFormat.JSONL));
        assertSame(builder, builder.delimiter(CsvDelimiter.SEMICOLON));
        assertSame(builder, builder.encoding(StandardCharsets.ISO_8859_1));
        assertSame(builder, builder.withBom(true));
        assertSame(builder, builder.includeHeader(false));
        assertSame(builder, builder.pageSize(1000));
    }

    @Test
    void builderBuildReturnsConfiguredValues() {
        ExportOptions options = ExportOptions.builder()
                .format(ExportFormat.JSONL)
                .delimiter(CsvDelimiter.TAB)
                .encoding(StandardCharsets.ISO_8859_1)
                .withBom(true)
                .includeHeader(false)
                .pageSize(1000)
                .build();

        assertEquals(ExportFormat.JSONL, options.format());
        assertEquals(CsvDelimiter.TAB, options.delimiter());
        assertEquals(StandardCharsets.ISO_8859_1, options.encoding());
        assertTrue(options.withBom());
        assertFalse(options.includeHeader());
        assertEquals(1000, options.pageSize());
    }

    @Test
    void builderDefaultsAreAppliedWhenNotSet() {
        ExportOptions options = ExportOptions.builder().build();
        assertEquals(ExportFormat.CSV, options.format());
        assertEquals(CsvDelimiter.COMMA, options.delimiter());
        assertEquals(StandardCharsets.UTF_8, options.encoding());
        assertFalse(options.withBom());
        assertTrue(options.includeHeader());
        assertEquals(ExportOptions.DEFAULT_PAGE_SIZE, options.pageSize());
    }
}
