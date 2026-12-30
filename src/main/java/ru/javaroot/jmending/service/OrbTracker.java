package ru.javaroot.jmending.service;

import ru.javaroot.jmending.model.MergeStrategy;
import ru.javaroot.jmending.model.OrbContext;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class OrbTracker {

    private static final long CONTEXT_TTL_MS = 15_000L;

    private final ConcurrentHashMap<UUID, OrbContext> pendingDeaths = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    public OrbTracker(LongSupplier clock) {
        this.clock = clock;
    }

    public void putDeathContext(UUID entityId, OrbContext context) {
        if (entityId == null || context == null) {
            return;
        }
        pendingDeaths.put(entityId, context);
    }

    public OrbContext peekDeathContext(UUID entityId) {
        if (entityId == null) {
            return null;
        }
        OrbContext ctx = pendingDeaths.get(entityId);
        if (ctx == null) {
            return null;
        }
        if (clock.getAsLong() - ctx.createdAtMs() > CONTEXT_TTL_MS) {
            pendingDeaths.remove(entityId, ctx);
            return null;
        }
        return ctx;
    }

    public void prune() {
        long now = clock.getAsLong();
        Iterator<Map.Entry<UUID, OrbContext>> iterator = pendingDeaths.entrySet().iterator();
        while (iterator.hasNext()) {
            OrbContext ctx = iterator.next().getValue();
            if (now - ctx.createdAtMs() > CONTEXT_TTL_MS) {
                iterator.remove();
            }
        }
    }

    public void clear() {
        pendingDeaths.clear();
    }

    public int pendingCount() {
        return pendingDeaths.size();
    }

    public static double mergeMultiplier(
            int targetXp,
            double targetMult,
            int sourceXp,
            double sourceMult,
            MergeStrategy strategy
    ) {
        double safeTarget = sanitize(targetMult);
        double safeSource = sanitize(sourceMult);
        if (strategy == MergeStrategy.MIN) {
            return Math.min(safeTarget, safeSource);
        }
        int xpA = Math.max(0, targetXp);
        int xpB = Math.max(0, sourceXp);
        long sum = (long) xpA + xpB;
        if (sum <= 0L) {
            return Math.min(safeTarget, safeSource);
        }
        return (xpA * safeTarget + xpB * safeSource) / (double) sum;
    }

    public static String mergeSourceKey(
            String targetKey,
            double targetMult,
            String sourceKey,
            double sourceMult
    ) {
        if (sanitize(sourceMult) < sanitize(targetMult)) {
            return sourceKey;
        }
        return targetKey;
    }

    private static double sanitize(double value) {
        if (!Double.isFinite(value) || value < 0.0) {
            return 0.0;
        }
        return value;
    }
}
