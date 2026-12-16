package com.shoppingcart.importexport.shared;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;

/**
 * Utility methods for CSV processing.
 */
public class CsvUtils {
    private CsvUtils() {}

    /**
     * Escapes a value for CSV output.
     *
     * @param value the value to escape
     * @return escaped CSV value
     */
    public static String escapeCsv(String value) {
        if (value == null) return "";
        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT)) {
            printer.printRecord(value);
            return sw.toString().trim();
        } catch (IOException e) {
            return value.replace("\"", "\"\"");
        }
    }

    /**
     * Joins a list of values into a CSV record.
     *
     * @param values the values to join
     * @return CSV record string
     */
    public static String joinCsv(List<String> values) {
        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT)) {
            printer.printRecord(values);
            return sw.toString().trim();
        } catch (IOException e) {
            return String.join(",", values);
        }
    }
}