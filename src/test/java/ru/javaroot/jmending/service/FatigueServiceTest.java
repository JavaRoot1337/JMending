package ru.javaroot.jmending.service;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.SourceKey;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FatigueServiceTest {

    @Test
    void decaysLinearlyAndRespectsBounds() {
        YamlConfiguration raw = new YamlConfiguration();
        raw.set("fatigue.player.enabled", true);
        raw.set("fatigue.player.default.free-threshold", 10.0);
        raw.set("fatigue.player.default.hard-cap", 50.0);
        raw.set("fatigue.player.default.min-multiplier", 0.2);
        raw.set("fatigue.player.default.recovery-per-minute", 10.0);
        raw.set("fatigue.player.default.weight", 1.0);
        raw.set("fatigue.global.enabled", false);

        AtomicLong now = new AtomicLong(1_000_000L);
        FatigueService service = new FatigueService(new MainConfig(raw), now::get);
        UUID player = UUID.randomUUID();
        String key = SourceKey.entity("ZOMBIE");

        assertEquals(1.0, service.playerMultiplier(player, key), 1e-6);

        service.recordUse(player, key, 10.0);
        assertEquals(1.0, service.playerMultiplier(player, key), 1e-6);

        service.recordUse(player, key, 20.0);
        assertEquals(0.6, service.playerMultiplier(player, key), 1e-6);

        service.recordUse(player, key, 50.0);
        assertEquals(0.2, service.playerMultiplier(player, key), 1e-6);

        now.addAndGet(4L * 60_000L);
        assertTrue(service.playerMultiplier(player, key) > 0.2);

        now.addAndGet(10L * 60_000L);
        assertEquals(1.0, service.playerMultiplier(player, key), 1e-6);
    }

    @Test
    void ignoresInvalidUnits() {
        MainConfig config = new MainConfig(new YamlConfiguration());
        AtomicLong now = new AtomicLong(1000L);
        FatigueService service = new FatigueService(config, now::get);
        UUID player = UUID.randomUUID();

        service.recordUse(player, SourceKey.FURNACE, Double.NaN);
        service.recordUse(player, SourceKey.FURNACE, -5.0);
        service.recordUse(player, SourceKey.FURNACE, 0.0);

        assertEquals(1.0, service.playerMultiplier(player, SourceKey.FURNACE), 1e-6);
        assertTrue(service.playerStatuses(player).isEmpty());
    }
}
