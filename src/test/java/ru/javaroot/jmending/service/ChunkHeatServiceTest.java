package ru.javaroot.jmending.service;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.SourceKey;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkHeatServiceTest {

    @Test
    void heatsUpAndPrunesExpiredBuckets() {
        YamlConfiguration raw = new YamlConfiguration();
        raw.set("anti-farm.chunk-heat.enabled", true);
        raw.set("anti-farm.chunk-heat.free-kills", 5);
        raw.set("anti-farm.chunk-heat.hard-cap-kills", 15);
        raw.set("anti-farm.chunk-heat.min-multiplier", 0.2);
        raw.set("anti-farm.chunk-heat.decay-per-minute", 5.0);

        AtomicLong now = new AtomicLong(10_000L);
        ChunkHeatService heat = new ChunkHeatService(new MainConfig(raw), now::get);
        String key = SourceKey.entity("ENDERMAN");

        double factor = 1.0;
        for (int i = 0; i < 5; i++) {
            factor = heat.recordKillAndFactor("world_the_end", 10, -4, key);
        }
        assertEquals(1.0, factor, 1e-6);

        for (int i = 0; i < 5; i++) {
            factor = heat.recordKillAndFactor("world_the_end", 10, -4, key);
        }
        assertEquals(0.6, factor, 1e-6);

        for (int i = 0; i < 10; i++) {
            factor = heat.recordKillAndFactor("world_the_end", 10, -4, key);
        }
        assertEquals(0.2, factor, 1e-6);
        assertEquals(1.0, heat.currentFactor("world_the_end", 11, -4, key), 1e-6);

        now.addAndGet(10L * 60_000L);
        heat.prune();
        assertEquals(0, heat.trackedBuckets());
        assertTrue(heat.currentFactor("world_the_end", 10, -4, key) == 1.0);
    }
}
