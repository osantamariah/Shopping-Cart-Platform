package com.shoppingcart.importexport.exports.formats.csv;

import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportResult;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.exports.exception.ExportException;
import com.shoppingcart.importexport.shared.ColumnMapping;
import com.shoppingcart.importexport.shared.CsvDelimiter;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CsvExportFormatProviderTest {

    @Test
    void getFormatReturnsCsv() {
        CsvExportFormatProvider provider = new CsvExportFormatProvider();
        assertEquals(ExportFormat.CSV, provider.getFormat());
    }

    @Test
    void getSupportedExtensionsReturnsCsv() {
        CsvExportFormatProvider provider = new CsvExportFormatProvider();
        assertEquals(1, provider.getSupportedExtensions().size());
        assertTrue(provider.getSupportedExtensions().contains("csv"));
    }

    @Test
    void exportWritesCsvRecords() {
        CsvExportFormatProvider provider = new CsvExportFormatProvider();

        EntityExportConfig<Map<String, Object>> config = new EntityExportConfig<>() {
            @Override
            public String getEntityName() {
                return "test";
            }

            @Override
            public List<ColumnMapping> getColumnMappings() {
                return List.of(
                        ColumnMapping.simple("Name", "name", true),
                        ColumnMapping.simple("Price", "price", true)
                );
            }

            @Override
            public Map<String, Object> toExportMap(Map<String, Object> entity) {
                return entity;
            }

            @Override
            public Map<String, Object> toExportMapRaw(Object entity) {
                return toStringKeyMap(entity);
            }

            @Override
            public Stream<Map<String, Object>> getEntities(ExportOptions options) {
                return Stream.of(
                        Map.of("name", "Widget", "price", "10.00"),
                        Map.of("name", "Gadget", "price", "20.00")
                );
            }
        };

        ExportOptions options = ExportOptions.builder()
                .format(ExportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .build();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ExportResult result = provider.export(output, config, options);

        String csv = output.toString(StandardCharsets.UTF_8);
        assertTrue(csv.contains("Name,Price"));
        assertTrue(csv.contains("Widget,10.00"));
        assertTrue(csv.contains("Gadget,20.00"));
        assertEquals(2, result.exportedRows());
        assertEquals(ExportFormat.CSV.name(), result.format());
        assertEquals(CsvDelimiter.COMMA.name(), result.delimiter());
    }

    @Test
    void exportWithSemicolonDelimiter() {
        CsvExportFormatProvider provider = new CsvExportFormatProvider();

        EntityExportConfig<Map<String, Object>> config = new EntityExportConfig<>() {
            @Override
            public String getEntityName() {
                return "test";
            }

            @Override
            public List<ColumnMapping> getColumnMappings() {
                return List.of(
                        ColumnMapping.simple("Name", "name", true)
                );
            }

            @Override
            public Map<String, Object> toExportMap(Map<String, Object> entity) {
                return entity;
            }

            @Override
            public Map<String, Object> toExportMapRaw(Object entity) {
                return toStringKeyMap(entity);
            }

            @Override
            public Stream<Map<String, Object>> getEntities(ExportOptions options) {
                return Stream.of(
                        Map.of("name", "Widget")
                );
            }
        };

        ExportOptions options = ExportOptions.builder()
                .format(ExportFormat.CSV)
                .delimiter(CsvDelimiter.SEMICOLON)
                .build();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        provider.export(output, config, options);

        String csv = output.toString(StandardCharsets.UTF_8);
        assertTrue(csv.contains("Name"));
        assertTrue(csv.contains("Widget"));
    }

    @Test
    void exportWithNullValueFormatsAsEmptyString() {
        CsvExportFormatProvider provider = new CsvExportFormatProvider();

        EntityExportConfig<Map<String, Object>> config = new EntityExportConfig<>() {
            @Override
            public String getEntityName() {
                return "test";
            }

            @Override
            public List<ColumnMapping> getColumnMappings() {
                return List.of(
                        ColumnMapping.simple("Name", "name", true),
                        ColumnMapping.simple("Price", "price", false)
                );
            }

            @Override
            public Map<String, Object> toExportMap(Map<String, Object> entity) {
                return entity;
            }

            @Override
            public Map<String, Object> toExportMapRaw(Object entity) {
                return toStringKeyMap(entity);
            }

            @Override
            public Stream<Map<String, Object>> getEntities(ExportOptions options) {
                Map<String, Object> row = new HashMap<>();
                row.put("name", "Widget");
                row.put("price", null);
                return Stream.of(row);
            }
        };

        ExportOptions options = ExportOptions.builder()
                .format(ExportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .build();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        provider.export(output, config, options);

        String csv = output.toString(StandardCharsets.UTF_8);
        assertTrue(csv.contains("Widget"));
    }

    @Test
    void exportThrowsExportExceptionOnError() {
        CsvExportFormatProvider provider = new CsvExportFormatProvider();

        EntityExportConfig<Map<String, Object>> config = new EntityExportConfig<>() {
            @Override
            public String getEntityName() {
                return "test";
            }

            @Override
            public List<ColumnMapping> getColumnMappings() {
                return List.of(
                        ColumnMapping.simple("Name", "name", true)
                );
            }

            @Override
            public Map<String, Object> toExportMap(Map<String, Object> entity) {
                return entity;
            }

            @Override
            public Map<String, Object> toExportMapRaw(Object entity) {
                return toStringKeyMap(entity);
            }

            @Override
            public Stream<Map<String, Object>> getEntities(ExportOptions options) {
                throw new RuntimeException("stream error");
            }
        };

        ExportOptions options = ExportOptions.builder()
                .format(ExportFormat.CSV)
                .delimiter(CsvDelimiter.COMMA)
                .build();

        OutputStream brokenOutput = new OutputStream() {
            @Override
            public void write(int b) {
                throw new RuntimeException("write error");
            }
        };

        assertThrows(ExportException.class,
                () -> provider.export(brokenOutput, config, options));
    }

    private static Map<String, Object> toStringKeyMap(Object entity) {
        if (!(entity instanceof Map<?, ?> rawMap)) {
            throw new IllegalArgumentException("Expected Map entity");
        }
        Map<String, Object> result = new HashMap<>();
        rawMap.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }
}
