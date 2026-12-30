package ru.javaroot.jmending.service;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.MendResult;
import ru.javaroot.jmending.model.SourceKey;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MendServiceTest {

    @Test
    void combinesOriginMultiplierAndClampsOutput() {
        YamlConfiguration raw = new YamlConfiguration();
        raw.set("mending.min-multiplier", 0.1);
        raw.set("mending.max-multiplier", 1.5);
        raw.set("fatigue.player.enabled", true);
        raw.set("fatigue.player.default.free-threshold", 100.0);
        raw.set("fatigue.player.default.hard-cap", 200.0);
        raw.set("fatigue.player.default.min-multiplier", 0.2);
        raw.set("fatigue.global.enabled", false);

        MainConfig config = new MainConfig(raw);
        AtomicLong now = new AtomicLong(1000L);
        FatigueService fatigue = new FatigueService(config, now::get);
        RepairAccumulator acc = new RepairAccumulator();
        MendService service = new MendService(config, fatigue, acc);
        UUID player = UUID.randomUUID();

        MendResult weak = service.process(player, "HAND", SourceKey.FURNACE, 0.2, "source", 2, 50, 5);
        assertEquals(0.2, weak.finalMultiplier(), 1e-6);
        assertEquals(0, weak.appliedRepair());
        assertEquals("source", weak.reasonTag());

        MendResult third = service.process(player, "HAND", SourceKey.FURNACE, 0.2, "source", 2, 50, 5);
        MendResult boost = service.process(player, "HAND", SourceKey.BOSS, 2.5, "normal", 2, 50, 5);
        assertEquals(0, third.appliedRepair());
        assertEquals(1.5, boost.finalMultiplier(), 1e-6);
        assertEquals(3, boost.appliedRepair());
    }
}
