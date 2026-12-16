package com.shoppingcart.importexport.imports.validation;

import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.shared.ColumnMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Validates import rows against configured validation rules.
 */
public class ImportValidator {

    /**
     * Validates a single row against all validation rules.
     *
     * @param rowData   the parsed row data
     * @param rules     the validation rules to apply
     * @param rowNumber the row number (for error reporting)
     * @return list of validation errors (empty if valid)
     */
    public List<ImportResult.ImportError> validateRow(Map<String, Object> rowData,
                                                      List<ValidationRule<?>> rules,
                                                      int rowNumber) {
        List<ImportResult.ImportError> errors = new ArrayList<>();

        for (ValidationRule<?> rule : rules) {
            Object value = getNestedValue(rowData, rule.fieldPath());
            if (!rule.predicate().test(value)) {
                errors.add(new ImportResult.ImportError(
                        rowNumber,
                        rule.fieldPath(),
                        rule.message(),
                        value == null ? "" : value.toString()
                ));
            }
        }

        return errors;
    }

    private Object getNestedValue(Map<String, Object> map, String path) {
        if (map == null || path == null) return null;
        String[] parts = path.split("\\.");
        Object current = map;
        for (String part : parts) {
            if (current instanceof Map<?, ?> m) {
                current = m.get(part);
            } else {
                return null;
            }
        }
        return current;
    }

    /**
     * Builder for creating validation rules fluently.
     */
    public static class ValidationRuleBuilder {
        private String fieldPath;
        private Predicate<Object> predicate;
        private String message;

        public ValidationRuleBuilder field(String fieldPath) {
            this.fieldPath = fieldPath;
            return this;
        }

        public ValidationRuleBuilder predicate(Predicate<Object> predicate) {
            this.predicate = predicate;
            return this;
        }

        public ValidationRuleBuilder message(String message) {
            this.message = message;
            return this;
        }

        public ValidationRuleBuilder notNull(String message) {
            this.predicate = v -> v != null;
            this.message = message;
            return this;
        }

        public ValidationRuleBuilder notBlank(String message) {
            this.predicate = v -> v != null && !v.toString().trim().isEmpty();
            this.message = message;
            return this;
        }

        public ValidationRuleBuilder minLength(int min, String message) {
            this.predicate = v -> v != null && v.toString().length() >= min;
            this.message = message;
            return this;
        }

        public ValidationRuleBuilder maxLength(int max, String message) {
            this.predicate = v -> v != null && v.toString().length() <= max;
            this.message = message;
            return this;
        }

        public ValidationRuleBuilder pattern(String regex, String message) {
            this.predicate = v -> v != null && v.toString().matches(regex);
            this.message = message;
            return this;
        }

        public ValidationRuleBuilder range(Number min, Number max, String message) {
            this.predicate = v -> {
                if (v == null) return false;
                try {
                    Number num = (v instanceof Number) ? (Number) v : Double.valueOf(v.toString());
                    return num.doubleValue() >= min.doubleValue() && num.doubleValue() <= max.doubleValue();
                } catch (Exception e) {
                    return false;
                }
            };
            this.message = message;
            return this;
        }

        public ValidationRule<?> build() {
            return new ValidationRule<>(fieldPath, predicate, message);
        }
    }

    /**
     * Creates a new validation rule builder.
     *
     * @return a new ValidationRuleBuilder
     */
    public static ValidationRuleBuilder rule() {
        return new ValidationRuleBuilder();
    }
}