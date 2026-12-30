package ru.javaroot.jmending.model;

public record MendResult(
        String sourceKey,
        int originalRepair,
        int appliedRepair,
        double originMultiplier,
        double playerFatigueMultiplier,
        double globalFatigueMultiplier,
        double finalMultiplier,
        double newRemainder,
        String reasonTag
) {
    public int percent() {
        return (int) Math.round(finalMultiplier * 100.0);
    }
}
