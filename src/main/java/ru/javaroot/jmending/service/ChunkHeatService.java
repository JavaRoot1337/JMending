package ru.javaroot.jmending.service;

import ru.javaroot.jmending.config.MainConfig;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class ChunkHeatService {

    private final ConcurrentHashMap<ChunkKey, HeatBucket> buckets = new ConcurrentHashMap<>();
    private final LongSupplier clock;
    private volatile MainConfig config;

    public ChunkHeatService(MainConfig config, LongSupplier clock) {
        this.config = config;
        this.clock = clock;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public double recordKillAndFactor(String worldName, int chunkX, int chunkZ, String sourceKey) {
        MainConfig.ChunkHeatSettings settings = config.chunkHeat();
        if (!settings.enabled()) {
            return 1.0;
        }
        long now = clock.getAsLong();
        ChunkKey key = new ChunkKey(worldName, chunkX, chunkZ, sourceKey);
        HeatBucket bucket = buckets.computeIfAbsent(key, k -> new HeatBucket(0.0, now));
        double current = bucket.add(1.0, now, settings.decayPerMinute());
        return multiplier(current, settings);
    }

    public double currentFactor(String worldName, int chunkX, int chunkZ, String sourceKey) {
        MainConfig.ChunkHeatSettings settings = config.chunkHeat();
        if (!settings.enabled()) {
            return 1.0;
        }
        HeatBucket bucket = buckets.get(new ChunkKey(worldName, chunkX, chunkZ, sourceKey));
        if (bucket == null) {
            return 1.0;
        }
        double current = bucket.decayed(clock.getAsLong(), settings.decayPerMinute());
        return multiplier(current, settings);
    }

    public void prune() {
        long now = clock.getAsLong();
        double decay = config.chunkHeat().decayPerMinute();
        Iterator<Map.Entry<ChunkKey, HeatBucket>> iterator = buckets.entrySet().iterator();
        while (iterator.hasNext()) {
            HeatBucket bucket = iterator.next().getValue();
            if (bucket.decayed(now, decay) <= 0.01) {
                iterator.remove();
            }
        }
    }

    public void clear() {
        buckets.clear();
    }

    public int trackedBuckets() {
        return buckets.size();
    }

    private static double multiplier(double count, MainConfig.ChunkHeatSettings settings) {
        if (!Double.isFinite(count) || count <= settings.freeKills()) {
            return 1.0;
        }
        if (count >= settings.hardCapKills()) {
            return settings.minMultiplier();
        }
        double ratio = (count - settings.freeKills()) / (double) (settings.hardCapKills() - settings.freeKills());
        return 1.0 - ratio * (1.0 - settings.minMultiplier());
    }

    public record ChunkKey(String world, int x, int z, String sourceKey) {
    }

    private static final class HeatBucket {

        private double count;
        private long updatedAtMs;

        private HeatBucket(double count, long updatedAtMs) {
            this.count = count;
            this.updatedAtMs = updatedAtMs;
        }

        private synchronized double decayed(long nowMs, double decayPerMinute) {
            if (nowMs <= updatedAtMs || decayPerMinute <= 0.0) {
                return count;
            }
            double elapsedMinutes = (nowMs - updatedAtMs) / 60_000.0;
            return Math.max(0.0, count - elapsedMinutes * decayPerMinute);
        }

        private synchronized double add(double delta, long nowMs, double decayPerMinute) {
            double next = decayed(nowMs, decayPerMinute) + delta;
            this.count = Math.min(100_000.0, next);
            this.updatedAtMs = Math.max(updatedAtMs, nowMs);
            return this.count;
        }
    }
}
