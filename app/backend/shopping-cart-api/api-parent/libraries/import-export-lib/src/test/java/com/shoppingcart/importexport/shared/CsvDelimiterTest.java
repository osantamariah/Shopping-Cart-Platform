package com.shoppingcart.importexport.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CsvDelimiterTest {

    @Test
    void fromCharReturnsMatchingDelimiter() {
        assertEquals(CsvDelimiter.COMMA, CsvDelimiter.fromChar(','));
        assertEquals(CsvDelimiter.SEMICOLON, CsvDelimiter.fromChar(';'));
        assertEquals(CsvDelimiter.TAB, CsvDelimiter.fromChar('\t'));
        assertEquals(CsvDelimiter.PIPE, CsvDelimiter.fromChar('|'));
    }

    @Test
    void fromCharDefaultsToCommaForUnknownChar() {
        assertEquals(CsvDelimiter.COMMA, CsvDelimiter.fromChar('x'));
    }

    @Test
    void detectReturnsCommaWhenCommasDominate() {
        byte[] sample = "a,b,c\n1,2,3\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(CsvDelimiter.COMMA, CsvDelimiter.detect(sample));
    }

    @Test
    void detectReturnsSemicolonWhenSemicolonsDominate() {
        byte[] sample = "a;b;c\n1;2;3\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(CsvDelimiter.SEMICOLON, CsvDelimiter.detect(sample));
    }

    @Test
    void detectReturnsTabWhenTabsDominate() {
        byte[] sample = "a\tb\tc\n1\t2\t3\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(CsvDelimiter.TAB, CsvDelimiter.detect(sample));
    }

    @Test
    void detectReturnsPipeWhenPipesDominate() {
        byte[] sample = "a|b|c\n1|2|3\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(CsvDelimiter.PIPE, CsvDelimiter.detect(sample));
    }

    @Test
    void detectDefaultsToCommaForEmptySample() {
        byte[] sample = new byte[0];
        assertEquals(CsvDelimiter.COMMA, CsvDelimiter.detect(sample));
    }

    @Test
    void getValueReturnsCorrectCharacter() {
        assertEquals(',', CsvDelimiter.COMMA.getValue());
        assertEquals(';', CsvDelimiter.SEMICOLON.getValue());
        assertEquals('\t', CsvDelimiter.TAB.getValue());
        assertEquals('|', CsvDelimiter.PIPE.getValue());
    }
}
