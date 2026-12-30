package ru.javaroot.jmending.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.junit.jupiter.api.Test;
import ru.javaroot.jmending.model.MergeStrategy;
import ru.javaroot.jmending.model.VillagerMode;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainConfigTest {

    @Test
    void loadsDefaultConfigResource() {
        InputStream stream = MainConfigTest.class.getClassLoader().getResourceAsStream("config.yml");
        assertNotNull(stream);
        YamlConfiguration raw = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        MainConfig config = new MainConfig(raw);

        assertEquals(MergeStrategy.WEIGHTED, config.mergeStrategy());
        assertEquals(VillagerMode.KEEP, config.villager().mode());
        assertEquals(0.15, config.spawnReasonMultiplier(CreatureSpawnEvent.SpawnReason.SPAWNER), 1e-6);
        assertEquals(1.35, config.spawnReasonMultiplier(CreatureSpawnEvent.SpawnReason.TRIAL_SPAWNER), 1e-6);
        assertTrue(config.isWorldEnabled("world"));
        assertTrue(config.fatigue().enabled());
        assertTrue(config.chunkHeat().enabled());
    }

    @Test
    void clampsBrokenValuesAndRespectsWorldFilters() {
        YamlConfiguration raw = new YamlConfiguration();
        raw.set("mending.min-multiplier", -5.0);
        raw.set("mending.max-multiplier", 99.0);
        raw.set("worlds.disabled", java.util.List.of("world_creative"));
        raw.set("anvil.max-material-repair-cost", 200);

        MainConfig config = new MainConfig(raw);
        assertEquals(0.0, config.minFinalMultiplier(), 1e-6);
        assertEquals(5.0, config.maxFinalMultiplier(), 1e-6);
        assertEquals(39, config.anvil().maxMaterialRepairCost());
        assertFalse(config.isWorldEnabled("world_creative"));
        assertTrue(config.isWorldEnabled("world"));
    }
}
