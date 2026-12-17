package com.shoppingcart.importexport.imports.formats.jsonl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shoppingcart.importexport.imports.api.ImportFormat;
import com.shoppingcart.importexport.imports.api.ImportOptions;
import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.imports.api.TestEntityImportConfig;
import com.shoppingcart.importexport.shared.CsvDelimiter;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JsonlImportFormatProviderTest {

    @Test
    void getFormatReturnsJsonl() {
        assertEquals(ImportFormat.JSONL, provider.getFormat());
    }

    @Test
    void getSupportedExtensionsReturnsJsonlNdjsonAndJson() {
        Set<String> extensions = provider.getSupportedExtensions();
        assertEquals(3, extensions.size());
        assertTrue(extensions.contains("jsonl"));
        assertTrue(extensions.contains("ndjson"));
        assertTrue(extensions.contains("json"));
    }

    private final JsonlImportFormatProvider provider = new JsonlImportFormatProvider(
            new ObjectMapper(),
            new com.shoppingcart.importexport.imports.validation.ImportValidator(),
            new com.shoppingcart.importexport.imports.validation.DuplicateDetector()
    );

    private final TestEntityImportConfig config = new TestEntityImportConfig();

    private InputStream jsonlInput(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void parseAndValidateImportsValidJsonlSuccessfully() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\",\"Status\":\"ACTIVE\"}\n" +
                "{\"Name\":\"Gadget\",\"Price\":\"20.00\",\"Status\":\"ACTIVE\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertTrue(result.valid());
        assertEquals(2, result.totalRows());
        assertEquals(2, result.validRows());
        assertEquals(0, result.errorRows());
        assertTrue(result.errors().isEmpty());
    }

    @Test
    void parseAndImportPersistsValidRows() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\",\"Status\":\"ACTIVE\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(false)
                .build();

        ImportResult result = provider.parseAndImport(jsonlInput(jsonl), config, options);

        assertTrue(result.valid());
        assertEquals(1, result.totalRows());
        assertEquals(1, result.validRows());
    }

    @Test
    void invalidJsonLineAddsError() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\"}\nnot json\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertFalse(result.valid());
        assertEquals(2, result.totalRows());
        assertEquals(1, result.validRows());
        assertEquals(1, result.errorRows());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("Invalid JSON")));
    }

    @Test
    void duplicateDetectionFlagsDuplicateUniqueKey() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\",\"Status\":\"ACTIVE\"}\n" +
                "{\"Name\":\"Widget\",\"Price\":\"20.00\",\"Status\":\"ACTIVE\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertFalse(result.valid());
        assertEquals(2, result.totalRows());
        assertEquals(1, result.validRows());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("Duplicate")));
    }

    @Test
    void maxRowsExceededAddsError() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\",\"Status\":\"ACTIVE\"}\n" +
                "{\"Name\":\"Gadget\",\"Price\":\"20.00\",\"Status\":\"ACTIVE\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .maxRows(1)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("Maximum rows exceeded")));
    }

    @Test
    void emptyLinesAreSkipped() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\",\"Status\":\"ACTIVE\"}\n\n" +
                "{\"Name\":\"Gadget\",\"Price\":\"20.00\",\"Status\":\"ACTIVE\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertTrue(result.valid());
        assertEquals(2, result.totalRows());
        assertEquals(2, result.validRows());
    }

    @Test
    void nonJsonObjectLineAddsError() {
        String jsonl = "[1,2,3]\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertFalse(result.valid());
        assertEquals(1, result.errorRows());
        assertTrue(result.errors().stream().anyMatch(e -> e.message().contains("JSON object")));
    }

    @Test
    void previewContainsFirstRows() {
        String jsonl = "{\"Name\":\"Widget\",\"Price\":\"10.00\",\"Status\":\"ACTIVE\"}\n" +
                "{\"Name\":\"Gadget\",\"Price\":\"20.00\",\"Status\":\"ACTIVE\"}\n" +
                "{\"Name\":\"Doohickey\",\"Price\":\"30.00\",\"Status\":\"ACTIVE\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), config, options);

        assertTrue(result.valid());
        assertTrue(result.preview().size() <= 10);
        assertTrue(result.preview().size() > 0);
        assertTrue(result.preview().get(0) instanceof Map);
    }

    @Test
    void parserExceptionFallsBackToRawValue() {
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

        String jsonl = "{\"BadPrice\":\"abc\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        ImportResult result = provider.parseAndValidate(jsonlInput(jsonl), configWithThrowingParser, options);

        assertTrue(result.valid());
        assertEquals(1, result.totalRows());
    }

    @Test
    void upsertErrorIsCapturedAsErrorRow() {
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

        String jsonl = "{\"Name\":\"Widget\"}\n";
        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(false)
                .build();

        ImportResult result = provider.parseAndImport(jsonlInput(jsonl), configWithThrowingUpsert, options);

        assertFalse(result.valid());
        assertEquals(1, result.totalRows());
        assertEquals(1, result.validRows());
        assertFalse(result.errors().isEmpty());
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
                .format(ImportFormat.JSONL)
                .delimiter(CsvDelimiter.COMMA)
                .validateOnly(true)
                .build();

        assertThrows(com.shoppingcart.importexport.imports.exception.ImportException.class,
                () -> provider.parseAndValidate(failingInputStream, config, options));
    }
}
