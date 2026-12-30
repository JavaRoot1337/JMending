package ru.javaroot.jmending.model;

public record OrbContext(
        String sourceKey,
        double baseMultiplier,
        boolean crowded,
        boolean hotChunk,
        double chunkHeatFactor,
        double crowdFactor,
        long createdAtMs
) {
    public double combinedOriginMultiplier() {
        return clampPositive(baseMultiplier) * clampPositive(crowdFactor) * clampPositive(chunkHeatFactor);
    }

    public String reasonTag() {
        if (crowded) {
            return "crowd";
        }
        if (hotChunk) {
            return "hotspot";
        }
        return sourceKey;
    }

    private static double clampPositive(double value) {
        if (!Double.isFinite(value) || value < 0.0) {
            return 0.0;
        }
        return value;
    }
}
