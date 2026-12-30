package ru.javaroot.jmending.model;

import java.util.Locale;

public final class SourceKey {

    public static final String UNKNOWN = "OTHER";
    public static final String FURNACE = "FURNACE";
    public static final String VILLAGER_TRADE = "VILLAGER_TRADE";
    public static final String FISHING = "FISHING";
    public static final String BREED = "BREED";
    public static final String BLOCK_BREAK = "BLOCK_BREAK";
    public static final String EXP_BOTTLE = "EXP_BOTTLE";
    public static final String GRINDSTONE = "GRINDSTONE";
    public static final String RAID = "RAID";
    public static final String TRIAL_SPAWNER = "TRIAL_SPAWNER";
    public static final String BOSS = "BOSS";

    private SourceKey() {
    }

    public static String entity(String entityTypeName) {
        if (entityTypeName == null || entityTypeName.isBlank()) {
            return UNKNOWN;
        }
        return "ENTITY:" + entityTypeName.trim().toUpperCase(Locale.ROOT);
    }

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return UNKNOWN;
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean isEntity(String key) {
        return key != null && key.startsWith("ENTITY:");
    }
}
