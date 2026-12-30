package ru.javaroot.jmending.service;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepairAccumulatorTest {

    @Test
    void preservesFractionalRepairAcrossOrbs() {
        RepairAccumulator acc = new RepairAccumulator();
        UUID player = UUID.randomUUID();
        int total = 0;
        for (int i = 0; i < 5; i++) {
            total += acc.accumulate(player, "HAND", 0.4, 100);
        }
        assertEquals(2, total);
        assertEquals(0.0, acc.peek(player, "HAND"), 1e-6);
    }

    @Test
    void resetsRemainderWhenRepairReachesMaxDamage() {
        RepairAccumulator acc = new RepairAccumulator();
        UUID player = UUID.randomUUID();
        int applied = acc.accumulate(player, "CHEST", 5.7, 3);
        assertEquals(3, applied);
        assertEquals(0.0, acc.peek(player, "CHEST"), 1e-6);
    }

    @Test
    void handlesInvalidInputsSafely() {
        RepairAccumulator acc = new RepairAccumulator();
        UUID player = UUID.randomUUID();
        assertEquals(0, acc.accumulate(player, "HAND", Double.NaN, 10));
        assertEquals(0, acc.accumulate(player, "HAND", -2.0, 10));
        assertEquals(0, acc.accumulate(player, "HAND", 2.0, 0));
    }
}
