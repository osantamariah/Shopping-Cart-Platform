package com.shoppingcart.importexport.imports.api;

import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import com.shoppingcart.importexport.imports.exception.ImportException;
import com.shoppingcart.importexport.imports.spi.ImportFormatProvider;
import com.shoppingcart.importexport.shared.FormatNotSupportedException;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Default implementation of ImportService.
 * Delegates to format-specific providers.
 */
@Service
public class ImportServiceImpl implements ImportService {

    private final Map<ImportFormat, ImportFormatProvider> importProviders;

    public ImportServiceImpl(List<ImportFormatProvider> importProviders) {
        this.importProviders = importProviders.stream()
                .collect(Collectors.toMap(ImportFormatProvider::getFormat, p -> p));
    }

    @Override
    public ImportResult validate(InputStream input, EntityImportConfig config, ImportOptions options) {
        ImportFormatProvider provider = importProviders.get(options.format());
        if (provider == null) {
            throw new FormatNotSupportedException("Import format not supported: " + options.format());
        }
        return provider.parseAndValidate(input, config, options);
    }

    @Override
    public ImportResult importData(InputStream input, EntityImportConfig config, ImportOptions options) {
        ImportFormatProvider provider = importProviders.get(options.format());
        if (provider == null) {
            throw new FormatNotSupportedException("Import format not supported: " + options.format());
        }
        return provider.parseAndImport(input, config, options);
    }

    @Override
    public Set<ImportFormat> getSupportedFormats() {
        return importProviders.keySet();
    }
}