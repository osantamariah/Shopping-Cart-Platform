package com.shoppingcart.importexport.imports.validation;

import java.util.function.Predicate;

/**
 * A validation rule for a single field.
 *
 * @param fieldPath the field path (supports nested via dot notation)
 * @param predicate the predicate to test the field value
 * @param message   the error message if validation fails
 * @param <T>       the field type
 */
public record ValidationRule<T>(
        String fieldPath,
        Predicate<Object> predicate,
        String message
) {}