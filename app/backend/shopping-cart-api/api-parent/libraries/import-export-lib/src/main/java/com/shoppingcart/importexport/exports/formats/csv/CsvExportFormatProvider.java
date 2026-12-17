package com.shoppingcart.importexport.exports.formats.csv;

import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportResult;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.exports.exception.ExportException;
import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.shoppingcart.importexport.shared.ColumnMapping;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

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
        return exportTyped(output, config, options);
    }

    private <E> ExportResult exportTyped(OutputStream output, EntityExportConfig<E> config, ExportOptions options) {
        try {
            CSVFormat format = CSVFormat.Builder.create()
                    .setDelimiter(options.delimiter().getValue())
                    .setHeader(config.getColumnMappings().stream()
                            .map(ColumnMapping::header)
                            .toArray(String[]::new))
                    .setQuoteMode(QuoteMode.MINIMAL)
                    .get();

            try (CSVPrinter printer = new CSVPrinter(
                    new OutputStreamWriter(output, options.encoding()),
                    format)) {

                long exportedRows = 0;

                try (Stream<E> entities = config.getEntities(options)) {
                    Iterator<E> iterator = entities.iterator();
                    while (iterator.hasNext()) {
                        E entity = iterator.next();
                        Map<String, Object> exportMap = config.toExportMap(entity);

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
