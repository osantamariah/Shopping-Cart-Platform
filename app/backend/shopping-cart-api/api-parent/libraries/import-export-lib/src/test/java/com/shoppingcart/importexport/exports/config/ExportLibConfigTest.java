package com.shoppingcart.importexport.exports.config;

import com.shoppingcart.importexport.exports.api.ExportService;
import com.shoppingcart.importexport.exports.api.ExportServiceImpl;
import com.shoppingcart.importexport.exports.formats.csv.CsvExportFormatProvider;
import com.shoppingcart.importexport.exports.formats.jsonl.JsonlExportFormatProvider;
import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExportLibConfigTest {

    @Test
    void csvExportFormatProviderBeanCreatesCsvProvider() {
        ExportLibConfig config = new ExportLibConfig();
        ExportFormatProvider provider = config.csvExportFormatProvider();
        assertNotNull(provider);
        assertInstanceOf(CsvExportFormatProvider.class, provider);
    }

    @Test
    void jsonlExportFormatProviderBeanCreatesJsonlProvider() {
        ExportLibConfig config = new ExportLibConfig();
        ObjectMapper mapper = new ObjectMapper();
        ExportFormatProvider provider = config.jsonlExportFormatProvider(mapper);
        assertNotNull(provider);
        assertInstanceOf(JsonlExportFormatProvider.class, provider);
    }

    @Test
    void exportServiceBeanCreatesExportService() {
        ExportLibConfig config = new ExportLibConfig();
        ExportService service = config.exportService(List.of());
        assertNotNull(service);
        assertInstanceOf(ExportServiceImpl.class, service);
    }
}
