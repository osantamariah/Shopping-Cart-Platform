package com.shoppingcart.importexport.imports.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DuplicateDetectorTest {

    @Test
    void isDuplicateReturnsFalseForNewValue() {
        DuplicateDetector detector = new DuplicateDetector();
        detector.reset("name");
        assertFalse(detector.isDuplicate("product-a"));
    }

    @Test
    void isDuplicateReturnsTrueAfterMarkSeen() {
        DuplicateDetector detector = new DuplicateDetector();
        detector.reset("name");
        detector.markSeen("product-a");
        assertTrue(detector.isDuplicate("product-a"));
    }

    @Test
    void resetClearsSeenValues() {
        DuplicateDetector detector = new DuplicateDetector();
        detector.reset("name");
        detector.markSeen("product-a");
        assertTrue(detector.isDuplicate("product-a"));
        detector.reset("name");
        assertFalse(detector.isDuplicate("product-a"));
    }

    @Test
    void getUniqueKeyReturnsConfiguredKey() {
        DuplicateDetector detector = new DuplicateDetector();
        detector.reset("sku");
        assertEquals("sku", detector.getUniqueKey());
    }
}
