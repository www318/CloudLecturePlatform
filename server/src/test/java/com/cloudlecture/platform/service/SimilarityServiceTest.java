package com.cloudlecture.platform.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SimilarityServiceTest {
    private final SimilarityService service = new SimilarityService();

    @Test void missingInputHasNoEvidence() {
        assertEquals(0.0, service.calculateSimilarity(null, "spring"));
        assertEquals(0.0, service.calculateSimilarity("", "spring"));
    }

    @Test void reversingWordsPreservesFrequency() {
        assertEquals(100.0, service.calculateSimilarity("java spring", "spring java"), 1e-9);
    }

    @Test void disjointTermsHaveZeroOverlap() {
        assertEquals(0.0, service.calculateSimilarity("java spring", "python flask"), 1e-9);
    }

    @Test void repeatedTermsChangeAngle() {
        assertEquals(200 / Math.sqrt(5), service.calculateSimilarity("java java spring", "java"), 1e-9);
    }
}
