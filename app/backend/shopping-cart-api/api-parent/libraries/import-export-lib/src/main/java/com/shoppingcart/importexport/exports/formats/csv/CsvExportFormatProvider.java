package com.shoppingcart.importexport.exports.formats.csv;

import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportResult;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.exports.exception.ExportException;
import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.shoppingcart.importexport.shared.ColumnMapping;
import com.shoppingcart.importexport.shared.CsvDelimiter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CSV export format provider.
 */
@Component
public class CsvExportFormatProvider implements ExportFormatProvider {

    @Override
    public ExportFormat getFormat() {
        return ExportFormat.CSV;
    }

    @Override
    public Set<String> getSupportedExtensions() {
        return Set.of("csv");
    }

    @Override
    public ExportResult export(OutputStream output, EntityExportConfig<?> config, ExportOptions options) {
        try {
            CSVFormat format = CSVFormat.Builder.create()
                    .setDelimiter(options.delimiter().getValue())
                    .setHeader(config.getColumnMappings().stream()
                            .map(ColumnMapping::header)
                            .toArray(String[]::new))
                    .setQuoteMode(QuoteMode.MINIMAL)
                    .build();

            try (CSVPrinter printer = new CSVPrinter(
                    new OutputStreamWriter(output, options.encoding()),
                    format)) {

                long exportedRows = 0;

                try (java.util.stream.Stream<?> entities = config.getEntities(options)) {
                    for (Object entity : entities.toList()) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> exportMap = config.toExportMapRaw(entity);

                        List<String> row = config.getColumnMappings().stream()
                                .map(mapping -> mapping.formatter().apply(exportMap.get(mapping.fieldPath())))
                                .toList();

                        printer.printRecord(row);
                        exportedRows++;
                    }
                }

                printer.flush();
                return ExportResult.of(0, exportedRows, ExportFormat.CSV, options.delimiter().name(), options.encoding().name());
            }
        } catch (Exception e) {
            throw new ExportException("Failed to export CSV", e);
        }
    }
}
