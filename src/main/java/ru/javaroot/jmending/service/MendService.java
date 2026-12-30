package ru.javaroot.jmending.service;

import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.MendResult;
import ru.javaroot.jmending.model.SourceKey;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MendService {

    private final FatigueService fatigue;
    private final RepairAccumulator accumulator;
    private final ConcurrentHashMap<UUID, MendResult> lastResults = new ConcurrentHashMap<>();
    private volatile MainConfig config;

    public MendService(MainConfig config, FatigueService fatigue, RepairAccumulator accumulator) {
        this.config = config;
        this.fatigue = fatigue;
        this.accumulator = accumulator;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public MendResult process(
            UUID playerId,
            String slotName,
            String sourceKey,
            double originMultiplier,
            String originReasonTag,
            int originalRepair,
            int itemDamage,
            int orbExperience
    ) {
        String key = SourceKey.normalize(sourceKey);
        if (originalRepair <= 0 || itemDamage <= 0) {
            return new MendResult(key, Math.max(0, originalRepair), 0, 1.0, 1.0, 1.0, 1.0, 0.0, "none");
        }
        MainConfig cfg = config;
        double safeOrigin = Double.isFinite(originMultiplier) && originMultiplier >= 0.0 ? originMultiplier : 1.0;
        double playerMult = fatigue.playerMultiplier(playerId, key);
        double globalMult = fatigue.globalMultiplier(key);
        double rawTotal = safeOrigin * playerMult * globalMult;
        double clamped = Math.max(cfg.minFinalMultiplier(), Math.min(cfg.maxFinalMultiplier(), rawTotal));
        double rawRepair = originalRepair * clamped;
        int applied = accumulator.accumulate(playerId, slotName, rawRepair, itemDamage);
        double units = Math.max(0.25, Math.min(10.0, orbExperience / 5.0));
        fatigue.recordUse(playerId, key, units);
        String reason = pickReason(safeOrigin, originReasonTag, playerMult, globalMult);
        MendResult result = new MendResult(
                key,
                originalRepair,
                applied,
                safeOrigin,
                playerMult,
                globalMult,
                clamped,
                accumulator.peek(playerId, slotName),
                reason
        );
        lastResults.put(playerId, result);
        return result;
    }

    public MendResult lastResult(UUID playerId) {
        return lastResults.get(playerId);
    }

    public void clearPlayer(UUID playerId) {
        lastResults.remove(playerId);
        accumulator.clearPlayer(playerId);
    }

    private static String pickReason(double originMult, String originTag, double playerMult, double globalMult) {
        if ("crowd".equals(originTag) || "hotspot".equals(originTag)) {
            return originTag;
        }
        double minFatigue = Math.min(playerMult, globalMult);
        if (minFatigue < originMult && minFatigue < 0.99) {
            return "fatigue";
        }
        if (originMult < 0.99) {
            return "source";
        }
        return "normal";
    }
}
