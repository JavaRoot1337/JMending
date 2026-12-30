package ru.javaroot.jmending.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigMigratorTest {

    @Test
    void mergesMissingKeysWithoutOverwritingCustomValues() {
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("a", 1);
        defaults.set("nested.x", "def");
        defaults.set("nested.y", true);

        YamlConfiguration current = new YamlConfiguration();
        current.set("a", 42);
        current.set("nested.x", "custom");

        assertTrue(ConfigMigrator.mergeMissing(defaults, current));
        assertEquals(42, current.getInt("a"));
        assertEquals("custom", current.getString("nested.x"));
        assertTrue(current.getBoolean("nested.y"));
        assertFalse(ConfigMigrator.mergeMissing(defaults, current));
    }
}
