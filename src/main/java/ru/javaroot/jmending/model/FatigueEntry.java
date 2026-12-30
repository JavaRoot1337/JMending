package ru.javaroot.jmending.model;

public final class FatigueEntry {

    private double count;
    private long updatedAtMs;
    private boolean dirty;

    public FatigueEntry(double count, long updatedAtMs, boolean dirty) {
        this.count = sanitize(count);
        this.updatedAtMs = updatedAtMs;
        this.dirty = dirty;
    }

    public synchronized double decayedCount(long nowMs, double recoveryPerMinute) {
        if (nowMs <= updatedAtMs || recoveryPerMinute <= 0.0) {
            return count;
        }
        double elapsedMinutes = (nowMs - updatedAtMs) / 60_000.0;
        double next = Math.max(0.0, count - elapsedMinutes * recoveryPerMinute);
        return sanitize(next);
    }

    public synchronized double addAndDecay(double delta, long nowMs, double recoveryPerMinute, double maxCount) {
        double decayed = decayedCount(nowMs, recoveryPerMinute);
        double safeDelta = Double.isFinite(delta) && delta > 0.0 ? delta : 0.0;
        count = Math.min(maxCount, sanitize(decayed + safeDelta));
        updatedAtMs = Math.max(updatedAtMs, nowMs);
        dirty = true;
        return count;
    }

    public synchronized Snapshot snapshot(long nowMs, double recoveryPerMinute) {
        double current = decayedCount(nowMs, recoveryPerMinute);
        return new Snapshot(current, updatedAtMs, dirty);
    }

    public synchronized void markClean() {
        this.dirty = false;
    }

    public synchronized boolean isDirty() {
        return dirty;
    }

    public synchronized void updateStored(double newCount, long timestampMs) {
        this.count = sanitize(newCount);
        this.updatedAtMs = timestampMs;
        this.dirty = true;
    }

    private static double sanitize(double value) {
        if (!Double.isFinite(value) || value < 0.0) {
            return 0.0;
        }
        return value;
    }

    public record Snapshot(double count, long updatedAtMs, boolean dirty) {
    }
}
