package com.shoppingcart.importexport.imports.config;

import com.shoppingcart.importexport.imports.spi.ImportFormatProvider;
import com.shoppingcart.importexport.imports.api.ImportService;
import com.shoppingcart.importexport.imports.api.ImportServiceImpl;
import com.shoppingcart.importexport.imports.formats.csv.CsvImportFormatProvider;
import com.shoppingcart.importexport.imports.formats.jsonl.JsonlImportFormatProvider;
import com.shoppingcart.importexport.imports.validation.DuplicateDetector;
import com.shoppingcart.importexport.imports.validation.ImportValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ImportLibConfig {

    @Bean
    public ImportValidator importValidator() {
        return new ImportValidator();
    }

    @Bean
    public DuplicateDetector duplicateDetector() {
        return new DuplicateDetector();
    }

    @Bean
    public ImportFormatProvider csvImportFormatProvider(ImportValidator validator, DuplicateDetector detector) {
        return new CsvImportFormatProvider(validator, detector);
    }

    @Bean
    public ImportFormatProvider jsonlImportFormatProvider(ObjectMapper mapper, ImportValidator validator, DuplicateDetector detector) {
        return new JsonlImportFormatProvider(mapper, validator, detector);
    }

    @Bean
    public ImportService importService(List<ImportFormatProvider> importProviders) {
        return new ImportServiceImpl(importProviders);
    }
}