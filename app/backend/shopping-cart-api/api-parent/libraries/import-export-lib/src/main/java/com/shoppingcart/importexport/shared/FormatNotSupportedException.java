package com.shoppingcart.importexport.shared;

/**
 * Exception thrown when an import/export format is not supported.
 */
public class FormatNotSupportedException extends RuntimeException {
    public FormatNotSupportedException(String message) {
        super(message);
    }
}