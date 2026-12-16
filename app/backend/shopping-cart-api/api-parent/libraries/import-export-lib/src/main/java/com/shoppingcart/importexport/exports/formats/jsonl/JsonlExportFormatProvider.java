package com.shoppingcart.importexport.exports.formats.jsonl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportResult;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.exports.exception.ExportException;
import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.shoppingcart.importexport.shared.ColumnMapping;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * JSONL (newline-delimited JSON) export format provider.
 */
@Component
public class JsonlExportFormatProvider implements ExportFormatProvider {

    private final ObjectMapper objectMapper;

    public JsonlExportFormatProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ExportFormat getFormat() {
        return ExportFormat.JSONL;
    }

    @Override
    public Set<String> getSupportedExtensions() {
        return Set.of("jsonl", "ndjson");
    }

    @Override
    public ExportResult export(OutputStream output, EntityExportConfig<?> config, ExportOptions options) {
        try (OutputStreamWriter writer = new OutputStreamWriter(output, options.encoding())) {
            long exportedRows = 0;

            try (java.util.stream.Stream<?> entities = config.getEntities(options)) {
                for (Object entity : entities.toList()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> exportMap = config.toExportMapRaw(entity);

                    ObjectNode jsonNode = objectMapper.createObjectNode();
                    for (ColumnMapping mapping : config.getColumnMappings()) {
                        Object value = exportMap.get(mapping.fieldPath());
                        if (value != null) {
                            jsonNode.putPOJO(mapping.header(), value);
                        }
                    }

                    writer.write(objectMapper.writeValueAsString(jsonNode));
                    writer.write('\n');
                    exportedRows++;
                }
            }

            writer.flush();
            return ExportResult.of(0, exportedRows, ExportFormat.JSONL, "N/A", options.encoding().name());
        } catch (Exception e) {
            throw new ExportException("Failed to export JSONL", e);
        }
    }
}
