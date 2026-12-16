package com.shoppingcart.importexport.imports.validation;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

/**
 * Detects duplicate values during import using thread-safe set.
 * Resettable for each import operation.
 */
public class DuplicateDetector {
    private String uniqueKey;
    private final Set<String> seen = ConcurrentHashMap.newKeySet();

    /**
     * Resets the detector for a new import operation.
     *
     * @param uniqueKey the unique key field name
     */
    public void reset(String uniqueKey) {
        this.uniqueKey = uniqueKey;
        this.seen.clear();
    }

    /**
     * Checks if a value has been seen before.
     *
     * @param value the value to check
     * @return true if duplicate, false otherwise
     */
    public boolean isDuplicate(String value) {
        return seen.contains(value);
    }

    /**
     * Marks a value as seen.
     *
     * @param value the value to mark
     */
    public void markSeen(String value) {
        seen.add(value);
    }

    /**
     * Returns the current unique key field name.
     *
     * @return the unique key
     */
    public String getUniqueKey() {
        return uniqueKey;
    }
}