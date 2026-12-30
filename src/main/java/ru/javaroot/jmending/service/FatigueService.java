package ru.javaroot.jmending.service;

import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.config.SourceRule;
import ru.javaroot.jmending.model.FatigueEntry;
import ru.javaroot.jmending.model.SourceKey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class FatigueService {

    private static final double MAX_STORED_COUNT = 1_000_000.0;

    private final ConcurrentHashMap<UUID, ConcurrentHashMap<String, FatigueEntry>> players = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, FatigueEntry> global = new ConcurrentHashMap<>();
    private final LongSupplier clock;
    private volatile MainConfig config;

    public FatigueService(MainConfig config, LongSupplier clock) {
        this.config = config;
        this.clock = clock;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public double playerMultiplier(UUID playerId, String sourceKey) {
        MainConfig cfg = config;
        if (!cfg.fatigue().enabled()) {
            return 1.0;
        }
        String key = SourceKey.normalize(sourceKey);
        ConcurrentHashMap<String, FatigueEntry> map = players.get(playerId);
        if (map == null) {
            return 1.0;
        }
        FatigueEntry entry = map.get(key);
        if (entry == null) {
            return 1.0;
        }
        SourceRule rule = cfg.fatigue().ruleFor(key);
        double decayed = entry.decayedCount(clock.getAsLong(), rule.recoveryPerMinute());
        return rule.multiplierFor(decayed);
    }

    public double globalMultiplier(String sourceKey) {
        MainConfig cfg = config;
        if (!cfg.globalFatigue().enabled()) {
            return 1.0;
        }
        String key = SourceKey.normalize(sourceKey);
        FatigueEntry entry = global.get(key);
        if (entry == null) {
            return 1.0;
        }
        SourceRule rule = cfg.globalFatigue().ruleFor(key);
        double decayed = entry.decayedCount(clock.getAsLong(), rule.recoveryPerMinute());
        return rule.multiplierFor(decayed);
    }

    public void recordUse(UUID playerId, String sourceKey, double units) {
        if (!Double.isFinite(units) || units <= 0.0) {
            return;
        }
        long now = clock.getAsLong();
        String key = SourceKey.normalize(sourceKey);
        MainConfig cfg = config;
        if (cfg.fatigue().enabled()) {
            SourceRule rule = cfg.fatigue().ruleFor(key);
            double weighted = units * rule.weight();
            if (weighted > 0.0) {
                ConcurrentHashMap<String, FatigueEntry> map = players.computeIfAbsent(playerId, id -> new ConcurrentHashMap<>());
                FatigueEntry entry = map.computeIfAbsent(key, k -> new FatigueEntry(0.0, now, true));
                entry.addAndDecay(weighted, now, rule.recoveryPerMinute(), MAX_STORED_COUNT);
            }
        }
        if (cfg.globalFatigue().enabled()) {
            SourceRule rule = cfg.globalFatigue().ruleFor(key);
            double weighted = units * rule.weight();
            if (weighted > 0.0) {
                FatigueEntry entry = global.computeIfAbsent(key, k -> new FatigueEntry(0.0, now, true));
                entry.addAndDecay(weighted, now, rule.recoveryPerMinute(), MAX_STORED_COUNT);
            }
        }
    }

    public void loadPlayer(UUID playerId, Map<String, FatigueEntry.Snapshot> loaded) {
        ConcurrentHashMap<String, FatigueEntry> map = new ConcurrentHashMap<>();
        for (Map.Entry<String, FatigueEntry.Snapshot> item : loaded.entrySet()) {
            String key = SourceKey.normalize(item.getKey());
            FatigueEntry.Snapshot snap = item.getValue();
            if (snap.count() > 0.0) {
                map.put(key, new FatigueEntry(snap.count(), snap.updatedAtMs(), false));
            }
        }
        players.put(playerId, map);
    }

    public void loadGlobal(Map<String, FatigueEntry.Snapshot> loaded) {
        global.clear();
        for (Map.Entry<String, FatigueEntry.Snapshot> item : loaded.entrySet()) {
            String key = SourceKey.normalize(item.getKey());
            FatigueEntry.Snapshot snap = item.getValue();
            if (snap.count() > 0.0) {
                global.put(key, new FatigueEntry(snap.count(), snap.updatedAtMs(), false));
            }
        }
    }

    public Map<String, FatigueEntry.Snapshot> snapshotPlayer(UUID playerId, boolean onlyDirty) {
        ConcurrentHashMap<String, FatigueEntry> map = players.get(playerId);
        if (map == null || map.isEmpty()) {
            return Map.of();
        }
        long now = clock.getAsLong();
        MainConfig cfg = config;
        Map<String, FatigueEntry.Snapshot> out = new HashMap<>();
        for (Map.Entry<String, FatigueEntry> item : map.entrySet()) {
            FatigueEntry entry = item.getValue();
            if (onlyDirty && !entry.isDirty()) {
                continue;
            }
            SourceRule rule = cfg.fatigue().ruleFor(item.getKey());
            out.put(item.getKey(), entry.snapshot(now, rule.recoveryPerMinute()));
        }
        return out;
    }

    public Map<String, FatigueEntry.Snapshot> snapshotGlobal(boolean onlyDirty) {
        long now = clock.getAsLong();
        MainConfig cfg = config;
        Map<String, FatigueEntry.Snapshot> out = new HashMap<>();
        for (Map.Entry<String, FatigueEntry> item : global.entrySet()) {
            FatigueEntry entry = item.getValue();
            if (onlyDirty && !entry.isDirty()) {
                continue;
            }
            SourceRule rule = cfg.globalFatigue().ruleFor(item.getKey());
            out.put(item.getKey(), entry.snapshot(now, rule.recoveryPerMinute()));
        }
        return out;
    }

    public void markPlayerClean(UUID playerId, Map<String, FatigueEntry.Snapshot> flushed) {
        ConcurrentHashMap<String, FatigueEntry> map = players.get(playerId);
        if (map == null) {
            return;
        }
        for (Map.Entry<String, FatigueEntry.Snapshot> item : flushed.entrySet()) {
            FatigueEntry entry = map.get(item.getKey());
            if (entry != null && entry.snapshot(item.getValue().updatedAtMs(), 0.0).updatedAtMs() == item.getValue().updatedAtMs()) {
                entry.markClean();
            }
        }
    }

    public void markGlobalClean(Map<String, FatigueEntry.Snapshot> flushed) {
        for (Map.Entry<String, FatigueEntry.Snapshot> item : flushed.entrySet()) {
            FatigueEntry entry = global.get(item.getKey());
            if (entry != null && entry.snapshot(item.getValue().updatedAtMs(), 0.0).updatedAtMs() == item.getValue().updatedAtMs()) {
                entry.markClean();
            }
        }
    }

    public List<UUID> loadedPlayers() {
        return new ArrayList<>(players.keySet());
    }

    public void evictPlayer(UUID playerId) {
        players.remove(playerId);
    }

    public void resetPlayer(UUID playerId, String sourceKey) {
        if (sourceKey == null || sourceKey.isBlank()) {
            players.remove(playerId);
            return;
        }
        ConcurrentHashMap<String, FatigueEntry> map = players.get(playerId);
        if (map != null) {
            map.remove(SourceKey.normalize(sourceKey));
        }
    }

    public void resetAll(String sourceKey) {
        if (sourceKey == null || sourceKey.isBlank()) {
            players.clear();
            global.clear();
            return;
        }
        String key = SourceKey.normalize(sourceKey);
        global.remove(key);
        for (ConcurrentHashMap<String, FatigueEntry> map : players.values()) {
            map.remove(key);
        }
    }

    public List<SourceStatus> playerStatuses(UUID playerId) {
        ConcurrentHashMap<String, FatigueEntry> map = players.get(playerId);
        if (map == null || map.isEmpty()) {
            return List.of();
        }
        long now = clock.getAsLong();
        MainConfig cfg = config;
        List<SourceStatus> list = new ArrayList<>();
        for (Map.Entry<String, FatigueEntry> item : map.entrySet()) {
            String key = item.getKey();
            SourceRule rule = cfg.fatigue().ruleFor(key);
            double count = item.getValue().decayedCount(now, rule.recoveryPerMinute());
            if (count <= 0.01) {
                continue;
            }
            list.add(new SourceStatus(key, count, rule.multiplierFor(count)));
        }
        list.sort(Comparator.comparingDouble(SourceStatus::multiplier));
        return list;
    }

    public List<SourceStatus> topGlobal(int limit) {
        long now = clock.getAsLong();
        MainConfig cfg = config;
        List<SourceStatus> list = new ArrayList<>();
        for (Map.Entry<String, FatigueEntry> item : global.entrySet()) {
            String key = item.getKey();
            SourceRule rule = cfg.globalFatigue().ruleFor(key);
            double count = item.getValue().decayedCount(now, rule.recoveryPerMinute());
            if (count <= 0.01) {
                continue;
            }
            list.add(new SourceStatus(key, count, rule.multiplierFor(count)));
        }
        list.sort(Comparator.comparingDouble(SourceStatus::count).reversed());
        if (list.size() > limit) {
            return list.subList(0, limit);
        }
        return list;
    }

    public record SourceStatus(String sourceKey, double count, double multiplier) {
        public int percent() {
            return (int) Math.round(multiplier * 100.0);
        }
    }
}
