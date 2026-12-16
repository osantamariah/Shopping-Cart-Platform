package com.shoppingcart.importexport.imports.formats.csv;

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
import com.shoppingcart.importexport.shared.CsvDelimiter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CSV import format provider.
 * Auto-detects delimiter from first 1KB of file.
 */
@Component
public class CsvImportFormatProvider implements ImportFormatProvider {

    private final ImportValidator importValidator;
    private final DuplicateDetector duplicateDetector;

    public CsvImportFormatProvider(ImportValidator importValidator, DuplicateDetector duplicateDetector) {
        this.importValidator = importValidator;
        this.duplicateDetector = duplicateDetector;
    }

    @Override
    public ImportFormat getFormat() {
        return ImportFormat.CSV;
    }

    @Override
    public Set<String> getSupportedExtensions() {
        return Set.of("csv", "txt");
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
        try (BufferedInputStream bis = new BufferedInputStream(input)) {
            // Streaming: BufferedInputStream + CSVParser read the file row-by-row.
            // This keeps memory usage constant regardless of file size — no loading the
            // entire file into memory at once.
            bis.mark(1024);
            byte[] sample = bis.readNBytes(Math.min(1024, bis.available()));
            bis.reset();

            CsvDelimiter delimiter = options.delimiter() != null ? options.delimiter() : CsvDelimiter.detect(sample);

            CSVFormat format = CSVFormat.Builder.create()
                    .setDelimiter(delimiter.getValue())
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setTrim(true)
                    .setIgnoreEmptyLines(true)
                    .get();

            try (CSVParser parser = format.parse(
                    new InputStreamReader(bis, options.encoding()))) {

                List<String> headers = parser.getHeaderNames();
                validateHeaders(headers, config.getColumnMappings());

                List<ImportResult.ImportError> errors = new ArrayList<>();
                List<Map<String, Object>> preview = new ArrayList<>();
                int totalRows = 0;
                int validRows = 0;

                duplicateDetector.reset(config.getUniqueKey());

                for (CSVRecord record : parser) {
                    totalRows++;
                    if (totalRows > options.maxRows()) {
                        errors.add(new ImportResult.ImportError(
                                totalRows, "_file",
                                "Maximum rows exceeded: " + options.maxRows(), ""));
                        break;
                    }

                    Map<String, Object> rowData = parseRecord(record, headers, config.getColumnMappings());

                    // Validate row
                    List<ImportResult.ImportError> rowErrors = importValidator.validateRow(
                            rowData, config.getValidationRules(), totalRows);

                    // Check duplicates
                    Object uniqueValue = rowData.get(config.getUniqueKey());
                    if (uniqueValue != null) {
                        String uniqueKey = uniqueValue.toString();
                        if (duplicateDetector.isDuplicate(uniqueKey)) {
                            rowErrors.add(new ImportResult.ImportError(
                                    totalRows, config.getUniqueKey(),
                                    "Duplicate value in CSV: " + uniqueKey, uniqueKey));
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
                }

                if (errors.isEmpty()) {
                    return ImportResult.valid(totalRows, validRows, preview, delimiter.name(), options.encoding().name());
                } else {
                    return ImportResult.invalid(totalRows, validRows, errors, delimiter.name(), options.encoding().name());
                }

            }
        } catch (ImportException e) {
            throw e;
        } catch (Exception e) {
            throw new ImportException("Failed to process CSV import", e);
        }
    }

    private void validateHeaders(List<String> headers, List<ColumnMapping> mappings) {
        for (ColumnMapping mapping : mappings) {
            if (mapping.required() && !headers.contains(mapping.header())) {
                throw new ImportException("Required header missing: " + mapping.header());
            }
        }
    }

    private Map<String, Object> parseRecord(CSVRecord record, List<String> headers, List<ColumnMapping> mappings) {
        Map<String, Object> rowData = new HashMap<>();
        for (ColumnMapping mapping : mappings) {
            String header = mapping.header();
            int index = headers.indexOf(header);
            if (index >= 0 && record.isMapped(header)) {
                String value = record.get(header);
                try {
                    Object parsed = mapping.parser().apply(value);
                    rowData.put(mapping.fieldPath(), parsed);
                } catch (Exception e) {
                    rowData.put(mapping.fieldPath(), value);
                }
            } else if (mapping.required()) {
                rowData.put(mapping.fieldPath(), null);
            }
        }
        return rowData;
    }
}