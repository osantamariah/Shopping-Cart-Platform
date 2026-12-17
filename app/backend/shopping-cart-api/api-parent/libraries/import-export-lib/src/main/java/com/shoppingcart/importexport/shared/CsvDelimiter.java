package com.shoppingcart.importexport.shared;

import lombok.Getter;

import java.nio.charset.StandardCharsets;

/**
 * CSV delimiter options with auto-detection support.
 */
@Getter
public enum CsvDelimiter {
    COMMA(','),
    SEMICOLON(';'),
    TAB('\t'),
    PIPE('|');

    private final char value;

    CsvDelimiter(char value) {
        this.value = value;
    }

    /**
     * Finds the delimiter matching the given character.
     *
     * @param c the character to match
     * @return the matching delimiter, or COMMA if not found
     */
    public static CsvDelimiter fromChar(char c) {
        for (CsvDelimiter d : values()) {
            if (d.value == c) {
                return d;
            }
        }
        return COMMA;
    }

    /**
     * Auto-detects the delimiter from a sample of CSV data.
     *
     * @param sample the first bytes of the CSV file (typically 1KB)
     * @return the detected delimiter, defaulting to COMMA
     */
    public static CsvDelimiter detect(byte[] sample) {
        String text = new String(sample, StandardCharsets.UTF_8);
        int comma = count(text, ',');
        int semicolon = count(text, ';');
        int tab = count(text, '\t');
        int pipe = count(text, '|');

        int max = Math.max(Math.max(comma, semicolon), Math.max(tab, pipe));
        if (max == comma) return COMMA;
        if (max == semicolon) return SEMICOLON;
        if (max == tab) return TAB;
        return PIPE;
    }

    private static int count(String text, char c) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == c) count++;
        }
        return count;
    }
}