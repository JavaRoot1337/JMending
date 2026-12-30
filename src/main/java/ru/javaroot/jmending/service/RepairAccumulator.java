package ru.javaroot.jmending.service;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RepairAccumulator {

    private final ConcurrentHashMap<SlotKey, Double> remainders = new ConcurrentHashMap<>();

    public int accumulate(UUID playerId, String slotName, double rawRepair, int maxDamage) {
        if (!Double.isFinite(rawRepair) || rawRepair <= 0.0 || maxDamage <= 0) {
            return 0;
        }
        SlotKey key = new SlotKey(playerId, slotName == null ? "MAIN" : slotName);
        double[] appliedHolder = new double[1];
        remainders.compute(key, (k, existing) -> {
            double current = existing != null && Double.isFinite(existing) && existing >= 0.0 ? existing : 0.0;
            double total = current + rawRepair;
            int whole = (int) Math.floor(total);
            if (whole >= maxDamage) {
                appliedHolder[0] = maxDamage;
                return 0.0;
            }
            appliedHolder[0] = whole;
            double left = total - whole;
            return left < 1e-6 ? null : Math.min(left, 0.999999);
        });
        return (int) appliedHolder[0];
    }

    public double peek(UUID playerId, String slotName) {
        Double value = remainders.get(new SlotKey(playerId, slotName == null ? "MAIN" : slotName));
        return value == null ? 0.0 : value;
    }

    public void clearPlayer(UUID playerId) {
        remainders.keySet().removeIf(key -> key.playerId.equals(playerId));
    }

    public void clear() {
        remainders.clear();
    }

    private record SlotKey(UUID playerId, String slotName) {
    }
}
