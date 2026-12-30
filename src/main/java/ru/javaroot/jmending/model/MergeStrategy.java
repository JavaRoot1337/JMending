package ru.javaroot.jmending.model;

import java.util.Locale;

public enum MergeStrategy {
    WEIGHTED,
    MIN;

    public static MergeStrategy parse(String raw, MergeStrategy fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "MIN", "STRICT", "LOWEST" -> MIN;
            case "WEIGHTED", "AVERAGE", "AVG" -> WEIGHTED;
            default -> fallback;
        };
    }
}
