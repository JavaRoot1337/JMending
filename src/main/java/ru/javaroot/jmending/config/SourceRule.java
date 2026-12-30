package ru.javaroot.jmending.config;

public record SourceRule(
        double freeThreshold,
        double hardCap,
        double minMultiplier,
        double recoveryPerMinute,
        double weight
) {
    public SourceRule {
        freeThreshold = clamp(freeThreshold, 0.0, 100_000.0);
        hardCap = Math.max(freeThreshold + 1.0, clamp(hardCap, 1.0, 1_000_000.0));
        minMultiplier = clamp(minMultiplier, 0.0, 1.0);
        recoveryPerMinute = clamp(recoveryPerMinute, 0.0, 10_000.0);
        weight = clamp(weight, 0.0, 100.0);
    }

    public double multiplierFor(double count) {
        if (!Double.isFinite(count) || count <= freeThreshold) {
            return 1.0;
        }
        if (count >= hardCap) {
            return minMultiplier;
        }
        double ratio = (count - freeThreshold) / (hardCap - freeThreshold);
        return 1.0 - ratio * (1.0 - minMultiplier);
    }

    private static double clamp(double value, double min, double max) {
        if (!Double.isFinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}
