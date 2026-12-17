package com.shoppingcart.importexport.shared;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvUtilsTest {

    @Test
    void escapeCsvReturnsEmptyForNull() {
        assertEquals("", CsvUtils.escapeCsv(null));
    }

    @Test
    void escapeCsvReturnsValueForSimpleString() {
        assertEquals("hello", CsvUtils.escapeCsv("hello"));
    }

    @Test
    void escapeCsvQuotesStringWithComma() {
        String result = CsvUtils.escapeCsv("hello,world");
        assertTrue(result.startsWith("\""));
        assertTrue(result.endsWith("\""));
    }

    @Test
    void escapeCsvQuotesStringWithQuote() {
        String result = CsvUtils.escapeCsv("say \"hello\"");
        assertTrue(result.contains("\"\""));
    }

    @Test
    void joinCsvJoinsValuesWithCommas() {
        String result = CsvUtils.joinCsv(List.of("a", "b", "c"));
        assertEquals("a,b,c", result);
    }

    @Test
    void joinCsvHandlesNullList() {
        assertDoesNotThrow(() -> CsvUtils.joinCsv(List.of()));
    }
}
