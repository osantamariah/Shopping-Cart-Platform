package com.shoppingcart.importexport.exports.config;

import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.shoppingcart.importexport.exports.api.ExportService;
import com.shoppingcart.importexport.exports.api.ExportServiceImpl;
import com.shoppingcart.importexport.exports.formats.csv.CsvExportFormatProvider;
import com.shoppingcart.importexport.exports.formats.jsonl.JsonlExportFormatProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ExportLibConfig {

    @Bean
    public ExportFormatProvider csvExportFormatProvider() {
        return new CsvExportFormatProvider();
    }

    @Bean
    public ExportFormatProvider jsonlExportFormatProvider(com.fasterxml.jackson.databind.ObjectMapper mapper) {
        return new JsonlExportFormatProvider(mapper);
    }

    @Bean
    public ExportService exportService(List<ExportFormatProvider> exportProviders) {
        return new ExportServiceImpl(exportProviders);
    }
}