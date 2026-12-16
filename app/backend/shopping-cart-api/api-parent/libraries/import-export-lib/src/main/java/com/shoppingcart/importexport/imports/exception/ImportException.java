package com.shoppingcart.importexport.imports.exception;

/**
 * Exception thrown during import operations.
 */
public class ImportException extends RuntimeException {
    public ImportException(String message) {
        super(message);
    }

    public ImportException(String message, Throwable cause) {
        super(message, cause);
    }
}