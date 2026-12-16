package com.shoppingcart.importexport.imports.formats.jsonl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.shoppingcart.importexport.imports.api.ImportFormat;
import com.shoppingcart.importexport.imports.api.ImportOptions;
import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import com.shoppingcart.importexport.imports.exception.ImportException;
import com.shoppingcart.importexport.imports.spi.ImportFormatProvider;
import com.shoppingcart.importexport.imports.validation.DuplicateDetector;
import com.shoppingcart.importexport.imports.validation.ImportValidator;
import com.shoppingcart.importexport.imports.validation.ValidationRule;
import com.shoppingcart.importexport.shared.ColumnMapping;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * JSONL (newline-delimited JSON) import format provider.
 */
@Component
public class JsonlImportFormatProvider implements ImportFormatProvider {

    private final ObjectMapper objectMapper;
    private final ImportValidator importValidator;
    private final DuplicateDetector duplicateDetector;

    public JsonlImportFormatProvider(ObjectMapper objectMapper, ImportValidator importValidator, DuplicateDetector duplicateDetector) {
        this.objectMapper = objectMapper;
        this.importValidator = importValidator;
        this.duplicateDetector = duplicateDetector;
    }

    @Override
    public ImportFormat getFormat() {
        return ImportFormat.JSONL;
    }

    @Override
    public Set<String> getSupportedExtensions() {
        return Set.of("jsonl", "ndjson", "json");
    }

    @Override
    public ImportResult parseAndValidate(InputStream input, EntityImportConfig config, ImportOptions options) {
        return process(input, config, options, true);
    }

    @Override
    public ImportResult parseAndImport(InputStream input, EntityImportConfig config, ImportOptions options) {
        return process(input, config, options, false);
    }

    private ImportResult process(InputStream input, EntityImportConfig config, ImportOptions options, boolean validateOnly) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, options.encoding()))) {
            // Streaming: BufferedReader reads the file line-by-line.
            // Each JSONL record is parsed and processed independently, keeping memory
            // usage constant regardless of file size.
            List<ImportResult.ImportError> errors = new ArrayList<>();
            List<Map<String, Object>> preview = new ArrayList<>();
            int totalRows = 0;
            int validRows = 0;

            duplicateDetector.reset(config.getUniqueKey());

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                totalRows++;
                if (totalRows > options.maxRows()) {
                    errors.add(new ImportResult.ImportError(
                            totalRows, "_file",
                            "Maximum rows exceeded: " + options.maxRows(), ""));
                    break;
                }

                try {
                    JsonNode node = objectMapper.readTree(line);
                    if (!node.isObject()) {
                        errors.add(new ImportResult.ImportError(
                                totalRows, "_format", "Each line must be a JSON object", line));
                        continue;
                    }

                    Map<String, Object> rowData = parseJsonNode((ObjectNode) node, config.getColumnMappings());

                    List<ImportResult.ImportError> rowErrors = importValidator.validateRow(
                            rowData, config.getValidationRules(), totalRows);

                    Object uniqueValue = rowData.get(config.getUniqueKey());
                    if (uniqueValue != null) {
                        String uniqueKey = uniqueValue.toString();
                        if (duplicateDetector.isDuplicate(uniqueKey)) {
                            rowErrors.add(new ImportResult.ImportError(
                                    totalRows, config.getUniqueKey(),
                                    "Duplicate value in file: " + uniqueKey, uniqueKey));
                        } else {
                            duplicateDetector.markSeen(uniqueKey);
                        }
                    }

                    if (rowErrors.isEmpty()) {
                        validRows++;
                        if (preview.size() < 10) {
                            preview.add(rowData);
                        }

                        if (!validateOnly) {
                            Map<String, Object> resolved = config.resolveReferences(rowData);
                            config.upsert(resolved);
                        }
                    } else {
                        errors.addAll(rowErrors);
                    }
                } catch (Exception e) {
                    errors.add(new ImportResult.ImportError(
                            totalRows, "_parse", "Invalid JSON: " + e.getMessage(), line));
                }
            }

            if (errors.isEmpty()) {
                return ImportResult.valid(totalRows, validRows, preview, "JSONL", options.encoding().name());
            } else {
                return ImportResult.invalid(totalRows, validRows, errors, "JSONL", options.encoding().name());
            }
        } catch (Exception e) {
            throw new ImportException("Failed to process JSONL import", e);
        }
    }

    private Map<String, Object> parseJsonNode(ObjectNode node, List<ColumnMapping> mappings) {
        Map<String, Object> rowData = new HashMap<>();
        for (ColumnMapping mapping : mappings) {
            JsonNode valueNode = node.get(mapping.header());
            if (valueNode != null && !valueNode.isNull()) {
                try {
                    Object parsed = mapping.parser().apply(valueNode.asText());
                    rowData.put(mapping.fieldPath(), parsed);
                } catch (Exception e) {
                    rowData.put(mapping.fieldPath(), valueNode.asText());
                }
            } else if (mapping.required()) {
                rowData.put(mapping.fieldPath(), null);
            }
        }
        return rowData;
    }
}