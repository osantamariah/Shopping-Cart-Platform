package com.shoppingcart.importexport.imports.api;

import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportResult;
import com.shoppingcart.importexport.exports.api.ExportServiceImpl;
import com.shoppingcart.importexport.exports.config.EntityExportConfig;
import com.shoppingcart.importexport.exports.spi.ExportFormatProvider;
import com.shoppingcart.importexport.shared.FormatNotSupportedException;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExportServiceImplTest {

    @Test
    void exportDelegatesToProvider() {
        ExportFormatProvider provider = mock(ExportFormatProvider.class);
        when(provider.getFormat()).thenReturn(ExportFormat.CSV);
        when(provider.export(any(), any(), any()))
                .thenReturn(ExportResult.of(10, 10, ExportFormat.CSV, "COMMA", "UTF-8"));

        ExportServiceImpl service = new ExportServiceImpl(List.of(provider));
        ExportResult result = service.export(
                mock(OutputStream.class), mock(EntityExportConfig.class),
                ExportOptions.defaults());

        assertEquals(10, result.exportedRows());
        verify(provider, times(1)).export(any(), any(), any());
    }

    @Test
    void exportThrowsWhenFormatNotSupported() {
        ExportServiceImpl service = new ExportServiceImpl(List.of());

        assertThrows(FormatNotSupportedException.class,
                () -> service.export(
                        mock(OutputStream.class), mock(EntityExportConfig.class),
                        ExportOptions.builder().format(ExportFormat.JSONL).build()));
    }

    @Test
    void getSupportedFormatsReturnsProviderFormats() {
        ExportFormatProvider csvProvider = mock(ExportFormatProvider.class);
        when(csvProvider.getFormat()).thenReturn(ExportFormat.CSV);
        ExportFormatProvider jsonlProvider = mock(ExportFormatProvider.class);
        when(jsonlProvider.getFormat()).thenReturn(ExportFormat.JSONL);

        ExportServiceImpl service = new ExportServiceImpl(List.of(csvProvider, jsonlProvider));
        Set<ExportFormat> formats = service.getSupportedFormats();

        assertEquals(2, formats.size());
        assertTrue(formats.contains(ExportFormat.CSV));
        assertTrue(formats.contains(ExportFormat.JSONL));
    }

    @Test
    void getSupportedFormatsReturnsEmptyWhenNoProviders() {
        ExportServiceImpl service = new ExportServiceImpl(List.of());
        assertTrue(service.getSupportedFormats().isEmpty());
    }
}
