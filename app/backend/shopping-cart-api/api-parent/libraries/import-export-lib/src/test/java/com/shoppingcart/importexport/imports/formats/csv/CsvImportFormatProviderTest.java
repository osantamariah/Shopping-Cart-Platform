package com.shoppingcart.importexport.imports.formats.csv;

import com.shoppingcart.importexport.imports.api.ImportFormat;
import com.shoppingcart.importexport.imports.api.ImportOptions;
import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.imports.api.TestEntityImportConfig;
import com.shoppingcart.importexport.imports.exception.ImportException;
import com.shoppingcart.importexport.shared.CsvDelimiter;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportFormatProviderTest {

    @Test
    void getFormatReturnsCsv() {
        assertEquals(ImportFormat.CSV, provider.getFormat());
    }

    @Test
    void getSupportedExtensionsReturnsCsvAndTxt() {
        Set<String> extensions = provider.getSupportedExtensions();
        assertEquals(2, extensions.size());
        assertTrue(extensions.contains("csv"));
        assertTrue(extensions.contains("txt"));
    }

    private final CsvImportFormatProvider provider = new CsvImportFormatProvider(
            new com.shoppingcart.importexport.imports.validation.ImportValidator(),
            new com.shoppingcart.importexport.imports.validation.DuplicateDetector()
    );

    private final TestEntityImportConfig config = new TestEntityImportConfig();

    private InputStream csvInput(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void parseAndValidateImportsValidCsvSuccessfully() {
        String csv = "Name,Price,Status\nWidget,10.00,ACTIVE\nGadget,20.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertTrue(result.valid());
        assertEquals(2, result.totalRows());
        assertEquals(2, result.validRows());
        assertEquals(0, result.errorRows());
        assertTrue(result.errors().isEmpty());
    }

    @Test
    void parseAndImportPersistsValidRows() {
        String csv = "Name,Price,Status\nWidget,10.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(false)
                .build();

        ImportResult result = provider.parseAndImport(csvInput(csv), config, options);

        assertTrue(result.valid());
        assertEquals(1, result.totalRows());
        assertEquals(1, result.validRows());
    }

    @Test
    void validationCatchesMissingRequiredHeader() {
        String csv = "Price,Status\n10.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportException ex = assertThrows(ImportException.class,
                () -> provider.parseAndValidate(csvInput(csv), config, options));
        assertTrue(ex.getMessage().contains("Required header missing: Name"));
    }

    @Test
    void validationCatchesInvalidPrice() {
        String csv = "Name,Price,Status\nWidget,-5.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertFalse(result.valid());
        assertEquals(1, result.totalRows());
        assertEquals(0, result.validRows());
        assertEquals(1, result.errorRows());
        assertFalse(result.errors().isEmpty());
        assertEquals("Price must be >= 0", result.errors().get(0).message());
    }

    @Test
    void validationCatchesBlankName() {
        String csv = "Name,Price,Status\n,10.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertFalse(result.valid());
        assertEquals(0, result.validRows());
        assertEquals(1, result.errorRows());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("Name is required")));
    }

    @Test
    void duplicateDetectionFlagsDuplicateUniqueKey() {
        String csv = "Name,Price,Status\nWidget,10.00,ACTIVE\nWidget,20.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertFalse(result.valid());
        assertEquals(2, result.totalRows());
        assertEquals(1, result.validRows());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("Duplicate")));
    }

    @Test
    void maxRowsExceededAddsError() {
        String csv = "Name,Price,Status\nWidget,10.00,ACTIVE\nGadget,20.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .maxRows(1)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("Maximum rows exceeded")));
    }

    @Test
    void emptyCsvReturnsEmptyResult() {
        String csv = "Name,Price,Status\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertTrue(result.valid());
        assertEquals(0, result.totalRows());
        assertEquals(0, result.validRows());
    }

    @Test
    void previewContainsFirstRows() {
        String csv = "Name,Price,Status\nWidget,10.00,ACTIVE\nGadget,20.00,ACTIVE\nDoohickey,30.00,ACTIVE\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), config, options);

        assertTrue(result.valid());
        assertTrue(result.preview().size() <= 10);
        assertTrue(result.preview().size() > 0);
        assertTrue(result.preview().get(0) instanceof Map);
    }

    @Test
    void parserExceptionFallsBackToRawValue() {
        // Use a parser that throws to trigger the catch block in parseRecord
        com.shoppingcart.importexport.shared.ColumnMapping throwingParser = new com.shoppingcart.importexport.shared.ColumnMapping(
                "BadPrice", "badPrice", false,
                value -> { throw new NumberFormatException("not a number"); },
                value -> value == null ? "" : value.toString()
        );

        com.shoppingcart.importexport.imports.config.EntityImportConfig configWithThrowingParser =
                new com.shoppingcart.importexport.imports.config.EntityImportConfig() {
                    @Override
                    public String getEntityName() {
                        return "test";
                    }

                    @Override
                    public java.util.List<com.shoppingcart.importexport.shared.ColumnMapping> getColumnMappings() {
                        return java.util.List.of(throwingParser);
                    }

                    @Override
                    public String getUniqueKey() {
                        return "badPrice";
                    }

                    @Override
                    public java.util.Map<String, Object> resolveReferences(java.util.Map<String, Object> rowData) {
                        return rowData;
                    }

                    @Override
                    public java.util.List<com.shoppingcart.importexport.imports.validation.ValidationRule<?>> getValidationRules() {
                        return java.util.List.of();
                    }

                    @Override
                    public void upsert(java.util.Map<String, Object> resolvedData) {
                    }
                };

        String csv = "BadPrice\nabc\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(csvInput(csv), configWithThrowingParser, options);

        assertTrue(result.valid());
        assertEquals(1, result.totalRows());
    }

    @Test
    void upsertExceptionPropagatesAsImportException() {
        com.shoppingcart.importexport.imports.config.EntityImportConfig configWithThrowingUpsert =
                new com.shoppingcart.importexport.imports.config.EntityImportConfig() {
                    @Override
                    public String getEntityName() {
                        return "test";
                    }

                    @Override
                    public java.util.List<com.shoppingcart.importexport.shared.ColumnMapping> getColumnMappings() {
                        return java.util.List.of(
                                com.shoppingcart.importexport.shared.ColumnMapping.simple("Name", "name", true)
                        );
                    }

                    @Override
                    public String getUniqueKey() {
                        return "name";
                    }

                    @Override
                    public java.util.Map<String, Object> resolveReferences(java.util.Map<String, Object> rowData) {
                        return rowData;
                    }

                    @Override
                    public java.util.List<com.shoppingcart.importexport.imports.validation.ValidationRule<?>> getValidationRules() {
                        return java.util.List.of();
                    }

                    @Override
                    public void upsert(java.util.Map<String, Object> resolvedData) {
                        throw new RuntimeException("upsert failed");
                    }
                };

        String csv = "Name\nWidget\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(false)
                .build();

        assertThrows(com.shoppingcart.importexport.imports.exception.ImportException.class,
                () -> provider.parseAndImport(csvInput(csv), configWithThrowingUpsert, options));
    }

    @Test
    void inputStreamIOExceptionPropagatesAsImportException() {
        com.shoppingcart.importexport.imports.config.EntityImportConfig config =
                new com.shoppingcart.importexport.imports.config.EntityImportConfig() {
                    @Override
                    public String getEntityName() {
                        return "test";
                    }

                    @Override
                    public java.util.List<com.shoppingcart.importexport.shared.ColumnMapping> getColumnMappings() {
                        return java.util.List.of(
                                com.shoppingcart.importexport.shared.ColumnMapping.simple("Name", "name", true)
                        );
                    }

                    @Override
                    public String getUniqueKey() {
                        return "name";
                    }

                    @Override
                    public java.util.Map<String, Object> resolveReferences(java.util.Map<String, Object> rowData) {
                        return rowData;
                    }

                    @Override
                    public java.util.List<com.shoppingcart.importexport.imports.validation.ValidationRule<?>> getValidationRules() {
                        return java.util.List.of();
                    }

                    @Override
                    public void upsert(java.util.Map<String, Object> resolvedData) {
                    }
                };

        java.io.IOException streamFailure = new java.io.IOException("stream failure");
        InputStream failingInputStream = org.mockito.Mockito.mock(InputStream.class);
        try {
            org.mockito.Mockito.doThrow(streamFailure).when(failingInputStream).read();
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }

        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        assertThrows(com.shoppingcart.importexport.imports.exception.ImportException.class,
                () -> provider.parseAndValidate(failingInputStream, config, options));
    }
}
