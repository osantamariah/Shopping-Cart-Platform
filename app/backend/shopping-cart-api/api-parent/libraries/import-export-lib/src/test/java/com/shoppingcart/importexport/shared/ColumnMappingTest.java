package com.shoppingcart.importexport.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ColumnMappingTest {

    @Test
    void simpleMappingCreatesIdentityParserAndDefaultFormatter() {
        ColumnMapping mapping = ColumnMapping.simple("Name", "name", true);

        assertEquals("Name", mapping.header());
        assertEquals("name", mapping.fieldPath());
        assertTrue(mapping.required());
        assertEquals("value", mapping.parser().apply("value"));
        assertEquals("hello", mapping.formatter().apply("hello"));
        assertEquals("", mapping.formatter().apply(null));
    }

    @Test
    void withParserMappingUsesCustomParser() {
        ColumnMapping mapping = ColumnMapping.withParser("Price", "price", true, BigDecimal::new);

        assertEquals("Price", mapping.header());
        assertEquals("price", mapping.fieldPath());
        assertTrue(mapping.required());
        assertEquals(new java.math.BigDecimal("99.99"), mapping.parser().apply("99.99"));
    }

    @Test
    void withFormatterMappingUsesCustomFormatter() {
        ColumnMapping mapping = ColumnMapping.withFormatter("Status", "status", true, value -> value == null ? "UNKNOWN" : value.toString().toUpperCase());

        assertEquals("ACTIVE", mapping.formatter().apply("active"));
        assertEquals("UNKNOWN", mapping.formatter().apply(null));
    }

    @Test
    void fullMappingUsesBothCustomParserAndFormatter() {
        ColumnMapping mapping = ColumnMapping.full("Price", "price", true,
                BigDecimal::new,
                value -> value == null ? "0.00" : value.toString());

        assertEquals(new java.math.BigDecimal("10.50"), mapping.parser().apply("10.50"));
        assertEquals("10.5", mapping.formatter().apply(new java.math.BigDecimal("10.5")));
    }

    @Test
    void mappingsAreEqualWhenFieldsMatch() {
        ColumnMapping a = ColumnMapping.simple("Name", "name", true);
        ColumnMapping b = ColumnMapping.simple("Name", "name", true);

        assertEquals(a, b);
    }
}
