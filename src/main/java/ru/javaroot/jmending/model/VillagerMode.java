package ru.javaroot.jmending.model;

import java.util.Locale;

public enum VillagerMode {
    KEEP,
    RARE,
    REMOVE;

    public static VillagerMode parse(String raw, VillagerMode fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "RARE", "EXPENSIVE" -> RARE;
            case "REMOVE", "DISABLE", "DISABLED", "BLOCK" -> REMOVE;
            case "KEEP", "VANILLA" -> KEEP;
            default -> fallback;
        };
    }
}
