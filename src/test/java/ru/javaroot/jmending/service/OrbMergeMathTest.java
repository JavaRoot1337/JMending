package ru.javaroot.jmending.service;

import org.junit.jupiter.api.Test;
import ru.javaroot.jmending.model.MergeStrategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrbMergeMathTest {

    @Test
    void weightedMergePreventsWildOrbBypass() {
        double merged = OrbTracker.mergeMultiplier(100, 0.1, 1, 1.0, MergeStrategy.WEIGHTED);
        assertEquals((100 * 0.1 + 1.0) / 101.0, merged, 1e-6);
    }

    @Test
    void minMergeTakesLowestMultiplier() {
        double merged = OrbTracker.mergeMultiplier(1, 1.0, 50, 0.15, MergeStrategy.MIN);
        assertEquals(0.15, merged, 1e-6);
        assertEquals("FURNACE", OrbTracker.mergeSourceKey("ENTITY:ZOMBIE", 1.0, "FURNACE", 0.15));
    }

    @Test
    void handlesZeroAndNaNValues() {
        assertEquals(0.0, OrbTracker.mergeMultiplier(0, Double.NaN, 0, 0.5, MergeStrategy.WEIGHTED), 1e-6);
        assertEquals(0.0, OrbTracker.mergeMultiplier(10, -1.0, 10, 1.0, MergeStrategy.MIN), 1e-6);
    }
}
