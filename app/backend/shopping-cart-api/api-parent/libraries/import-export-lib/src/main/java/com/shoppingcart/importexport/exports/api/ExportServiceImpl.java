package com.shoppingcart.importexport.exports.api;

import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.exports.exception.ExportException;
import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.shoppingcart.importexport.shared.FormatNotSupportedException;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Default implementation of ExportService.
 * Delegates to format-specific providers.
 */
@Service
public class ExportServiceImpl implements ExportService {

    private final Map<ExportFormat, ExportFormatProvider> exportProviders;

    public ExportServiceImpl(List<ExportFormatProvider> exportProviders) {
        this.exportProviders = exportProviders.stream()
                .collect(Collectors.toMap(ExportFormatProvider::getFormat, p -> p));
    }

    @Override
    public ExportResult export(OutputStream output, EntityExportConfig<?> config, ExportOptions options) {
        ExportFormatProvider provider = exportProviders.get(options.format());
        if (provider == null) {
            throw new FormatNotSupportedException("Export format not supported: " + options.format());
        }
        return provider.export(output, config, options);
    }

    @Override
    public Set<ExportFormat> getSupportedFormats() {
        return exportProviders.keySet();
    }
}
