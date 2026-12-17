package com.shoppingcart.importexport.imports.config;

import com.shoppingcart.importexport.imports.api.ImportService;
import com.shoppingcart.importexport.imports.api.ImportServiceImpl;
import com.shoppingcart.importexport.imports.formats.csv.CsvImportFormatProvider;
import com.shoppingcart.importexport.imports.formats.jsonl.JsonlImportFormatProvider;
import com.shoppingcart.importexport.imports.spi.ImportFormatProvider;
import com.shoppingcart.importexport.imports.validation.DuplicateDetector;
import com.shoppingcart.importexport.imports.validation.ImportValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ImportLibConfigTest {

    @Test
    void importValidatorBeanCreatesValidator() {
        ImportLibConfig config = new ImportLibConfig();
        ImportValidator validator = config.importValidator();
        assertNotNull(validator);
    }

    @Test
    void duplicateDetectorBeanCreatesDetector() {
        ImportLibConfig config = new ImportLibConfig();
        DuplicateDetector detector = config.duplicateDetector();
        assertNotNull(detector);
    }

    @Test
    void csvImportFormatProviderBeanCreatesCsvProvider() {
        ImportLibConfig config = new ImportLibConfig();
        ImportValidator validator = config.importValidator();
        DuplicateDetector detector = config.duplicateDetector();
        ImportFormatProvider provider = config.csvImportFormatProvider(validator, detector);
        assertNotNull(provider);
        assertInstanceOf(CsvImportFormatProvider.class, provider);
    }

    @Test
    void jsonlImportFormatProviderBeanCreatesJsonlProvider() {
        ImportLibConfig config = new ImportLibConfig();
        ObjectMapper mapper = new ObjectMapper();
        ImportValidator validator = config.importValidator();
        DuplicateDetector detector = config.duplicateDetector();
        ImportFormatProvider provider = config.jsonlImportFormatProvider(mapper, validator, detector);
        assertNotNull(provider);
        assertInstanceOf(JsonlImportFormatProvider.class, provider);
    }

    @Test
    void importServiceBeanCreatesImportService() {
        ImportLibConfig config = new ImportLibConfig();
        ImportService service = config.importService(List.of());
        assertNotNull(service);
        assertInstanceOf(ImportServiceImpl.class, service);
    }
}
