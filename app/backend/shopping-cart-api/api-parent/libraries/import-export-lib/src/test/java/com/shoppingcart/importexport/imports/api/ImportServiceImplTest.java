package com.shoppingcart.importexport.imports.api;

import com.shoppingcart.importexport.imports.config.EntityImportConfig;
import com.shoppingcart.importexport.imports.spi.ImportFormatProvider;
import com.shoppingcart.importexport.shared.FormatNotSupportedException;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImportServiceImplTest {

    @Test
    void validateDelegatesToProvider() {
        ImportFormatProvider provider = mock(ImportFormatProvider.class);
        when(provider.getFormat()).thenReturn(ImportFormat.CSV);
        when(provider.parseAndValidate(any(), any(), any()))
                .thenReturn(ImportResult.empty("COMMA", "UTF-8"));

        ImportServiceImpl service = new ImportServiceImpl(List.of(provider));
        ImportResult result = service.validate(
                mock(InputStream.class), mock(EntityImportConfig.class),
                ImportOptions.defaults());

        assertTrue(result.valid());
        verify(provider, times(1)).parseAndValidate(any(), any(), any());
    }

    @Test
    void importDataDelegatesToProvider() {
        ImportFormatProvider provider = mock(ImportFormatProvider.class);
        when(provider.getFormat()).thenReturn(ImportFormat.CSV);
        when(provider.parseAndImport(any(), any(), any()))
                .thenReturn(ImportResult.empty("COMMA", "UTF-8"));

        ImportServiceImpl service = new ImportServiceImpl(List.of(provider));
        ImportResult result = service.importData(
                mock(InputStream.class), mock(EntityImportConfig.class),
                ImportOptions.defaults());

        assertTrue(result.valid());
        verify(provider, times(1)).parseAndImport(any(), any(), any());
    }

    @Test
    void validateThrowsWhenFormatNotSupported() {
        ImportServiceImpl service = new ImportServiceImpl(List.of());

        assertThrows(FormatNotSupportedException.class,
                () -> service.validate(
                        mock(InputStream.class), mock(EntityImportConfig.class),
                        ImportOptions.builder().format(ImportFormat.JSONL).build()));
    }

    @Test
    void importDataThrowsWhenFormatNotSupported() {
        ImportServiceImpl service = new ImportServiceImpl(List.of());

        assertThrows(FormatNotSupportedException.class,
                () -> service.importData(
                        mock(InputStream.class), mock(EntityImportConfig.class),
                        ImportOptions.builder().format(ImportFormat.JSONL).build()));
    }

    @Test
    void getSupportedFormatsReturnsProviderFormats() {
        ImportFormatProvider csvProvider = mock(ImportFormatProvider.class);
        when(csvProvider.getFormat()).thenReturn(ImportFormat.CSV);
        ImportFormatProvider jsonlProvider = mock(ImportFormatProvider.class);
        when(jsonlProvider.getFormat()).thenReturn(ImportFormat.JSONL);

        ImportServiceImpl service = new ImportServiceImpl(List.of(csvProvider, jsonlProvider));
        Set<ImportFormat> formats = service.getSupportedFormats();

        assertEquals(2, formats.size());
        assertTrue(formats.contains(ImportFormat.CSV));
        assertTrue(formats.contains(ImportFormat.JSONL));
    }

    @Test
    void getSupportedFormatsReturnsEmptyWhenNoProviders() {
        ImportServiceImpl service = new ImportServiceImpl(List.of());
        assertTrue(service.getSupportedFormats().isEmpty());
    }

    @Test
    void importOptionsBuilderEncoding() {
        ImportOptions options = ImportOptions.builder()
                .encoding(StandardCharsets.ISO_8859_1)
                .build();
        assertEquals(StandardCharsets.ISO_8859_1, options.encoding());
    }

    @Test
    void importOptionsBuilderWithBom() {
        ImportOptions options = ImportOptions.builder()
                .withBom(true)
                .build();
        assertTrue(options.withBom());
    }

    @Test
    void importOptionsBuilderAtomic() {
        ImportOptions options = ImportOptions.builder()
                .atomic(true)
                .build();
        assertTrue(options.atomic());
    }
}
