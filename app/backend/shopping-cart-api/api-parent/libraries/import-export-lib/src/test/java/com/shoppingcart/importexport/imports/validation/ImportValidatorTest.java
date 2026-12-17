package com.shoppingcart.importexport.imports.validation;

import com.shoppingcart.importexport.imports.api.ImportResult;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ImportValidatorTest {

    @Test
    void notBlankRuleFailsForNull() {
        ImportValidator validator = new ImportValidator();
        Map<String, Object> rowData = new HashMap<>();
        rowData.put("name", null);
        List<ImportResult.ImportError> errors = validator.validateRow(
                rowData,
                List.of(ImportValidator.rule().field("name").notBlank("Name is required").build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Name is required", errors.get(0).message());
        assertEquals("name", errors.get(0).field());
        assertEquals(1, errors.get(0).row());
    }

    @Test
    void notBlankRuleFailsForBlank() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("name", "   "),
                List.of(ImportValidator.rule().field("name").notBlank("Name is required").build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Name is required", errors.get(0).message());
    }

    @Test
    void notBlankRulePassesForNonBlank() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("name", "Product"),
                List.of(ImportValidator.rule().field("name").notBlank("Name is required").build()),
                1
        );
        assertTrue(errors.isEmpty());
    }

    @Test
    void patternRuleFailsForNonMatching() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("email", "not-an-email"),
                List.of(ImportValidator.rule()
                        .field("email")
                        .pattern("^[^@]+@[^@]+\\.[^@]+$", "Invalid email")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Invalid email", errors.get(0).message());
    }

    @Test
    void patternRulePassesForMatching() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("email", "user@example.com"),
                List.of(ImportValidator.rule()
                        .field("email")
                        .pattern("^[^@]+@[^@]+\\.[^@]+$", "Invalid email")
                        .build()),
                1
        );
        assertTrue(errors.isEmpty());
    }

    @Test
    void predicateRuleFailsForFalse() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("age", 16),
                List.of(ImportValidator.rule()
                        .field("age")
                        .predicate(v -> v instanceof Integer n && n >= 18)
                        .message("Must be 18 or older")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Must be 18 or older", errors.get(0).message());
    }

    @Test
    void predicateRulePassesForTrue() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("age", 25),
                List.of(ImportValidator.rule()
                        .field("age")
                        .predicate(v -> v instanceof Integer n && n >= 18)
                        .message("Must be 18 or older")
                        .build()),
                1
        );
        assertTrue(errors.isEmpty());
    }

    @Test
    void rangeRuleFailsBelowMin() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("price", -10.0),
                List.of(ImportValidator.rule()
                        .field("price")
                        .range(0, 1000, "Price out of range")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Price out of range", errors.get(0).message());
    }

    @Test
    void rangeRuleFailsAboveMax() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("price", 2000.0),
                List.of(ImportValidator.rule()
                        .field("price")
                        .range(0, 1000, "Price out of range")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
    }

    @Test
    void rangeRulePassesWithinRange() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("price", 500.0),
                List.of(ImportValidator.rule()
                        .field("price")
                        .range(0, 1000, "Price out of range")
                        .build()),
                1
        );
        assertTrue(errors.isEmpty());
    }

    @Test
    void notNullRuleFailsForNull() {
        ImportValidator validator = new ImportValidator();
        Map<String, Object> rowData = new HashMap<>();
        rowData.put("name", null);
        List<ImportResult.ImportError> errors = validator.validateRow(
                rowData,
                List.of(ImportValidator.rule().field("name").notNull("Name required").build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Name required", errors.get(0).message());
    }

    @Test
    void notNullRulePassesForNonNull() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("name", "Product"),
                List.of(ImportValidator.rule().field("name").notNull("Name required").build()),
                1
        );
        assertTrue(errors.isEmpty());
    }

    @Test
    void minLengthRuleFailsForShortString() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("code", "AB"),
                List.of(ImportValidator.rule()
                        .field("code")
                        .minLength(5, "Code too short")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Code too short", errors.get(0).message());
    }

    @Test
    void maxLengthRuleFailsForLongString() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("code", "ABCDEFGHIJK"),
                List.of(ImportValidator.rule()
                        .field("code")
                        .maxLength(5, "Code too long")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Code too long", errors.get(0).message());
    }

    @Test
    void validateRowCollectsErrorsFromMultipleRules() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("name", "", "price", -5.0),
                List.of(
                        ImportValidator.rule().field("name").notBlank("Name required").build(),
                        ImportValidator.rule().field("price").range(0, 1000, "Price invalid").build()
                ),
                1
        );
        assertEquals(2, errors.size());
    }

    @Test
    void validateRowWithNullMapReturnsErrors() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                null,
                List.of(ImportValidator.rule().field("name").notNull("Name required").build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Name required", errors.get(0).message());
    }

    @Test
    void validateRowWithNullFieldPathReturnsErrors() {
        ImportValidator validator = new ImportValidator();
        Map<String, Object> rowData = Map.of("name", "Product");
        List<ImportResult.ImportError> errors = validator.validateRow(
                rowData,
                List.of(new com.shoppingcart.importexport.imports.validation.ValidationRule<>(null,
                        v -> v != null, "Field required")),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Field required", errors.get(0).message());
    }

    @Test
    void nestedPathWithNonMapIntermediateReturnsNull() {
        ImportValidator validator = new ImportValidator();
        Map<String, Object> rowData = new HashMap<>();
        Map<String, Object> inner = new HashMap<>();
        inner.put("name", "Widget");
        rowData.put("outer", inner); // outer is a Map, but outer.name is not a Map
        List<ImportResult.ImportError> errors = validator.validateRow(
                rowData,
                List.of(ImportValidator.rule()
                        .field("outer.name.missing")
                        .notNull("Nested field required")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
    }

    @Test
    void rangeRuleWithNonNumericValueReturnsError() {
        ImportValidator validator = new ImportValidator();
        List<ImportResult.ImportError> errors = validator.validateRow(
                Map.of("price", "not-a-number"),
                List.of(ImportValidator.rule()
                        .field("price")
                        .range(0, 1000, "Price out of range")
                        .build()),
                1
        );
        assertFalse(errors.isEmpty());
        assertEquals("Price out of range", errors.get(0).message());
    }
}
