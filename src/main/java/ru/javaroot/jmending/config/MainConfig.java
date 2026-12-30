package ru.javaroot.jmending.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.CreatureSpawnEvent;
import ru.javaroot.jmending.model.MergeStrategy;
import ru.javaroot.jmending.model.SourceKey;
import ru.javaroot.jmending.model.VillagerMode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class MainConfig {

    private final StorageSettings storage;
    private final int autosaveSeconds;
    private final Set<String> allowedWorlds;
    private final Set<String> disabledWorlds;
    private final boolean ignoreCreative;
    private final boolean consumeFullOrb;
    private final MergeStrategy mergeStrategy;
    private final double minFinalMultiplier;
    private final double maxFinalMultiplier;
    private final Map<CreatureSpawnEvent.SpawnReason, Double> spawnReasonMultipliers;
    private final Map<String, Double> orbReasonMultipliers;
    private final Map<String, Double> entityMultipliers;
    private final Set<EntityType> bossEntities;
    private final CrowdSettings crowd;
    private final ChunkHeatSettings chunkHeat;
    private final FatigueSettings fatigue;
    private final GlobalFatigueSettings globalFatigue;
    private final AnvilSettings anvil;
    private final CatalystSettings catalyst;
    private final VillagerSettings villager;
    private final FeedbackSettings feedback;

    public MainConfig(FileConfiguration raw) {
        this.storage = StorageSettings.load(raw.getConfigurationSection("storage"));
        this.autosaveSeconds = clampInt(raw.getInt("autosave-seconds", 60), 10, 3600);
        this.allowedWorlds = normalizeSet(raw.getStringList("worlds.allowed"));
        this.disabledWorlds = normalizeSet(raw.getStringList("worlds.disabled"));
        this.ignoreCreative = raw.getBoolean("mending.ignore-creative", true);
        this.consumeFullOrb = raw.getBoolean("mending.consume-full-orb", false);
        this.mergeStrategy = MergeStrategy.parse(raw.getString("mending.merge-strategy"), MergeStrategy.WEIGHTED);
        this.minFinalMultiplier = clampDouble(raw.getDouble("mending.min-multiplier", 0.05), 0.0, 1.0);
        this.maxFinalMultiplier = Math.max(
                this.minFinalMultiplier,
                clampDouble(raw.getDouble("mending.max-multiplier", 1.5), 0.1, 5.0)
        );
        this.spawnReasonMultipliers = loadSpawnReasons(raw.getConfigurationSection("sources.spawn-reasons"));
        this.orbReasonMultipliers = loadStringMultipliers(raw.getConfigurationSection("sources.orb-reasons"));
        this.entityMultipliers = loadStringMultipliers(raw.getConfigurationSection("sources.entities"));
        this.bossEntities = loadEntityTypes(raw.getStringList("sources.boss-entities"));
        this.crowd = CrowdSettings.load(raw.getConfigurationSection("anti-farm.crowd"));
        this.chunkHeat = ChunkHeatSettings.load(raw.getConfigurationSection("anti-farm.chunk-heat"));
        this.fatigue = FatigueSettings.load(raw.getConfigurationSection("fatigue.player"));
        this.globalFatigue = GlobalFatigueSettings.load(raw.getConfigurationSection("fatigue.global"));
        this.anvil = AnvilSettings.load(raw.getConfigurationSection("anvil"));
        this.catalyst = CatalystSettings.load(raw.getConfigurationSection("catalyst"));
        this.villager = VillagerSettings.load(raw.getConfigurationSection("villager-mending"));
        this.feedback = FeedbackSettings.load(raw.getConfigurationSection("feedback"));
    }

    public boolean isWorldEnabled(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return true;
        }
        String key = worldName.toLowerCase(Locale.ROOT);
        if (disabledWorlds.contains(key)) {
            return false;
        }
        return allowedWorlds.isEmpty() || allowedWorlds.contains(key);
    }

    public double spawnReasonMultiplier(CreatureSpawnEvent.SpawnReason reason) {
        if (reason == null) {
            return 1.0;
        }
        return spawnReasonMultipliers.getOrDefault(reason, 1.0);
    }

    public double orbReasonMultiplier(String key) {
        if (key == null) {
            return 1.0;
        }
        return orbReasonMultipliers.getOrDefault(key.toUpperCase(Locale.ROOT), 1.0);
    }

    public double entityMultiplier(EntityType type) {
        if (type == null) {
            return 1.0;
        }
        if (bossEntities.contains(type)) {
            return orbReasonMultipliers.getOrDefault(SourceKey.BOSS, 1.5);
        }
        return entityMultipliers.getOrDefault(type.name(), 1.0);
    }

    public boolean isBoss(EntityType type) {
        return type != null && bossEntities.contains(type);
    }

    public StorageSettings storage() {
        return storage;
    }

    public int autosaveSeconds() {
        return autosaveSeconds;
    }

    public boolean ignoreCreative() {
        return ignoreCreative;
    }

    public boolean consumeFullOrb() {
        return consumeFullOrb;
    }

    public MergeStrategy mergeStrategy() {
        return mergeStrategy;
    }

    public double minFinalMultiplier() {
        return minFinalMultiplier;
    }

    public double maxFinalMultiplier() {
        return maxFinalMultiplier;
    }

    public CrowdSettings crowd() {
        return crowd;
    }

    public ChunkHeatSettings chunkHeat() {
        return chunkHeat;
    }

    public FatigueSettings fatigue() {
        return fatigue;
    }

    public GlobalFatigueSettings globalFatigue() {
        return globalFatigue;
    }

    public AnvilSettings anvil() {
        return anvil;
    }

    public CatalystSettings catalyst() {
        return catalyst;
    }

    public VillagerSettings villager() {
        return villager;
    }

    public FeedbackSettings feedback() {
        return feedback;
    }

    private static Map<CreatureSpawnEvent.SpawnReason, Double> loadSpawnReasons(ConfigurationSection section) {
        Map<CreatureSpawnEvent.SpawnReason, Double> map = new EnumMap<>(CreatureSpawnEvent.SpawnReason.class);
        if (section == null) {
            return Collections.unmodifiableMap(map);
        }
        for (String key : section.getKeys(false)) {
            try {
                CreatureSpawnEvent.SpawnReason reason = CreatureSpawnEvent.SpawnReason.valueOf(key.toUpperCase(Locale.ROOT));
                map.put(reason, clampDouble(section.getDouble(key, 1.0), 0.0, 5.0));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Collections.unmodifiableMap(map);
    }

    private static Map<String, Double> loadStringMultipliers(ConfigurationSection section) {
        Map<String, Double> map = new HashMap<>();
        if (section == null) {
            return Collections.unmodifiableMap(map);
        }
        for (String key : section.getKeys(false)) {
            map.put(key.toUpperCase(Locale.ROOT), clampDouble(section.getDouble(key, 1.0), 0.0, 5.0));
        }
        return Collections.unmodifiableMap(map);
    }

    private static Set<EntityType> loadEntityTypes(List<String> names) {
        Set<EntityType> set = new HashSet<>();
        for (String name : names) {
            if (name == null || name.isBlank()) {
                continue;
            }
            try {
                set.add(EntityType.valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Collections.unmodifiableSet(set);
    }

    private static Set<String> normalizeSet(List<String> raw) {
        Set<String> set = new HashSet<>();
        for (String entry : raw) {
            if (entry != null && !entry.isBlank()) {
                set.add(entry.trim().toLowerCase(Locale.ROOT));
            }
        }
        return Collections.unmodifiableSet(set);
    }

    static double clampDouble(double value, double min, double max) {
        if (!Double.isFinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public record StorageSettings(
            String type,
            String sqliteFile,
            String host,
            int port,
            String database,
            String username,
            String password,
            String params,
            int poolSize,
            long maxLifetimeMs
    ) {
        static StorageSettings load(ConfigurationSection s) {
            if (s == null) {
                return new StorageSettings("sqlite", "jmending.db", "127.0.0.1", 3306, "jmending", "root", "", "useSSL=false&characterEncoding=utf8", 6, 1_800_000L);
            }
            ConfigurationSection mysql = s.getConfigurationSection("mysql");
            String type = s.getString("type", "sqlite").trim().toLowerCase(Locale.ROOT);
            String sqliteFile = s.getString("sqlite-file", "jmending.db");
            String host = mysql != null ? mysql.getString("host", "127.0.0.1") : "127.0.0.1";
            int port = mysql != null ? clampInt(mysql.getInt("port", 3306), 1, 65535) : 3306;
            String database = mysql != null ? mysql.getString("database", "jmending") : "jmending";
            String username = mysql != null ? mysql.getString("username", "root") : "root";
            String password = mysql != null ? mysql.getString("password", "") : "";
            String params = mysql != null ? mysql.getString("params", "useSSL=false&characterEncoding=utf8") : "useSSL=false&characterEncoding=utf8";
            int poolSize = mysql != null ? clampInt(mysql.getInt("pool-size", 6), 1, 32) : 6;
            long maxLifetime = mysql != null ? Math.max(60_000L, mysql.getLong("max-lifetime-ms", 1_800_000L)) : 1_800_000L;
            return new StorageSettings(type, sqliteFile, host, port, database, username, password, params, poolSize, maxLifetime);
        }
    }

    public record CrowdSettings(boolean enabled, double radius, int threshold, double multiplier) {
        static CrowdSettings load(ConfigurationSection s) {
            if (s == null) {
                return new CrowdSettings(true, 8.0, 12, 0.25);
            }
            return new CrowdSettings(
                    s.getBoolean("enabled", true),
                    clampDouble(s.getDouble("radius", 8.0), 1.0, 32.0),
                    clampInt(s.getInt("threshold", 12), 2, 200),
                    clampDouble(s.getDouble("multiplier", 0.25), 0.0, 1.0)
            );
        }
    }

    public record ChunkHeatSettings(
            boolean enabled,
            int freeKills,
            int hardCapKills,
            double minMultiplier,
            double decayPerMinute
    ) {
        static ChunkHeatSettings load(ConfigurationSection s) {
            if (s == null) {
                return new ChunkHeatSettings(true, 18, 90, 0.2, 2.0);
            }
            int free = clampInt(s.getInt("free-kills", 18), 1, 10_000);
            int hard = Math.max(free + 1, clampInt(s.getInt("hard-cap-kills", 90), 2, 50_000));
            return new ChunkHeatSettings(
                    s.getBoolean("enabled", true),
                    free,
                    hard,
                    clampDouble(s.getDouble("min-multiplier", 0.2), 0.0, 1.0),
                    clampDouble(s.getDouble("decay-per-minute", 2.0), 0.0, 1000.0)
            );
        }
    }

    public record FatigueSettings(boolean enabled, SourceRule defaultRule, Map<String, SourceRule> overrides) {
        static FatigueSettings load(ConfigurationSection s) {
            SourceRule fallback = new SourceRule(30.0, 180.0, 0.15, 2.0, 1.0);
            if (s == null) {
                return new FatigueSettings(true, fallback, Map.of());
            }
            boolean enabled = s.getBoolean("enabled", true);
            SourceRule def = readRule(s.getConfigurationSection("default"), fallback);
            Map<String, SourceRule> map = new HashMap<>();
            ConfigurationSection overrides = s.getConfigurationSection("overrides");
            if (overrides != null) {
                for (String key : overrides.getKeys(false)) {
                    ConfigurationSection node = overrides.getConfigurationSection(key);
                    if (node != null) {
                        map.put(key.toUpperCase(Locale.ROOT), readRule(node, def));
                    }
                }
            }
            return new FatigueSettings(enabled, def, Collections.unmodifiableMap(map));
        }

        public SourceRule ruleFor(String sourceKey) {
            if (sourceKey == null) {
                return defaultRule;
            }
            String upper = sourceKey.toUpperCase(Locale.ROOT);
            SourceRule exact = overrides.get(upper);
            if (exact != null) {
                return exact;
            }
            if (upper.startsWith("ENTITY:")) {
                SourceRule entityRule = overrides.get(upper.substring(7));
                if (entityRule != null) {
                    return entityRule;
                }
            }
            return defaultRule;
        }
    }

    public record GlobalFatigueSettings(boolean enabled, SourceRule defaultRule, Map<String, SourceRule> overrides) {
        static GlobalFatigueSettings load(ConfigurationSection s) {
            SourceRule fallback = new SourceRule(120.0, 800.0, 0.35, 6.0, 1.0);
            if (s == null) {
                return new GlobalFatigueSettings(true, fallback, Map.of());
            }
            boolean enabled = s.getBoolean("enabled", true);
            SourceRule def = readRule(s.getConfigurationSection("default"), fallback);
            Map<String, SourceRule> map = new HashMap<>();
            ConfigurationSection overrides = s.getConfigurationSection("overrides");
            if (overrides != null) {
                for (String key : overrides.getKeys(false)) {
                    ConfigurationSection node = overrides.getConfigurationSection(key);
                    if (node != null) {
                        map.put(key.toUpperCase(Locale.ROOT), readRule(node, def));
                    }
                }
            }
            return new GlobalFatigueSettings(enabled, def, Collections.unmodifiableMap(map));
        }

        public SourceRule ruleFor(String sourceKey) {
            if (sourceKey == null) {
                return defaultRule;
            }
            String upper = sourceKey.toUpperCase(Locale.ROOT);
            SourceRule exact = overrides.get(upper);
            if (exact != null) {
                return exact;
            }
            if (upper.startsWith("ENTITY:")) {
                SourceRule entityRule = overrides.get(upper.substring(7));
                if (entityRule != null) {
                    return entityRule;
                }
            }
            return defaultRule;
        }
    }

    private static SourceRule readRule(ConfigurationSection section, SourceRule fallback) {
        if (section == null) {
            return fallback;
        }
        return new SourceRule(
                section.getDouble("free-threshold", fallback.freeThreshold()),
                section.getDouble("hard-cap", fallback.hardCap()),
                section.getDouble("min-multiplier", fallback.minMultiplier()),
                section.getDouble("recovery-per-minute", fallback.recoveryPerMinute()),
                section.getDouble("weight", fallback.weight())
        );
    }

    public record AnvilSettings(
            boolean preventTooExpensive,
            int maxMaterialRepairCost,
            boolean resetPenaltyOnMaterialRepair,
            int catalystRepairCost,
            double catalystRepairPercent
    ) {
        static AnvilSettings load(ConfigurationSection s) {
            if (s == null) {
                return new AnvilSettings(true, 15, true, 3, 1.0);
            }
            return new AnvilSettings(
                    s.getBoolean("prevent-too-expensive", true),
                    clampInt(s.getInt("max-material-repair-cost", 15), 1, 39),
                    s.getBoolean("reset-penalty-on-material-repair", true),
                    clampInt(s.getInt("catalyst-repair-cost", 3), 0, 39),
                    clampDouble(s.getDouble("catalyst-repair-percent", 1.0), 0.1, 1.0)
            );
        }
    }

    public record CatalystSettings(
            boolean enabled,
            Material material,
            String name,
            List<String> lore,
            double bossDropChance,
            double raidDropChance,
            double trialDropChance
    ) {
        static CatalystSettings load(ConfigurationSection s) {
            if (s == null) {
                return new CatalystSettings(true, Material.ECHO_SHARD, "&#7CE7FFЯдро починки", List.of("&7Чинит предмет на наковальне без штрафа опыта"), 1.0, 0.35, 0.15);
            }
            Material mat = Material.matchMaterial(s.getString("material", "ECHO_SHARD"));
            if (mat == null || mat == Material.AIR || mat == Material.CAVE_AIR || mat == Material.VOID_AIR) {
                mat = Material.ECHO_SHARD;
            }
            return new CatalystSettings(
                    s.getBoolean("enabled", true),
                    mat,
                    s.getString("name", "&#7CE7FFЯдро починки"),
                    s.getStringList("lore"),
                    clampDouble(s.getDouble("drops.boss-chance", 1.0), 0.0, 1.0),
                    clampDouble(s.getDouble("drops.raid-chance", 0.35), 0.0, 1.0),
                    clampDouble(s.getDouble("drops.trial-loot-chance", 0.15), 0.0, 1.0)
            );
        }
    }

    public record VillagerSettings(VillagerMode mode, int rareEmeraldCost) {
        static VillagerSettings load(ConfigurationSection s) {
            if (s == null) {
                return new VillagerSettings(VillagerMode.KEEP, 48);
            }
            return new VillagerSettings(
                    VillagerMode.parse(s.getString("mode"), VillagerMode.KEEP),
                    clampInt(s.getInt("rare-emerald-cost", 48), 1, 64)
            );
        }
    }

    public record FeedbackSettings(boolean actionbarEnabled, double warnBelowMultiplier, long throttleMs) {
        static FeedbackSettings load(ConfigurationSection s) {
            if (s == null) {
                return new FeedbackSettings(true, 0.65, 4000L);
            }
            return new FeedbackSettings(
                    s.getBoolean("actionbar-enabled", true),
                    clampDouble(s.getDouble("warn-below-multiplier", 0.65), 0.0, 1.0),
                    Math.max(500L, s.getLong("throttle-ms", 4000L))
            );
        }
    }
}
