package ru.javaroot.jmending.list;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.OrbContext;
import ru.javaroot.jmending.model.SourceKey;
import ru.javaroot.jmending.service.ChunkHeatService;
import ru.javaroot.jmending.service.OrbTracker;

import java.util.Collection;
import java.util.UUID;

public final class EntityOriginList implements Listener {

    private final NamespacedKey spawnReasonKey;
    private final NamespacedKey orbSourceKey;
    private final NamespacedKey orbMultKey;
    private final NamespacedKey orbReasonTagKey;
    private final OrbTracker orbTracker;
    private final ChunkHeatService chunkHeat;
    private volatile MainConfig config;

    public EntityOriginList(JavaPlugin plug, MainConfig config, OrbTracker orbTracker, ChunkHeatService chunkHeat) {
        this.spawnReasonKey = new NamespacedKey(plug, "spawn_reason");
        this.orbSourceKey = new NamespacedKey(plug, "orb_source");
        this.orbMultKey = new NamespacedKey(plug, "orb_mult");
        this.orbReasonTagKey = new NamespacedKey(plug, "orb_reason");
        this.config = config;
        this.orbTracker = orbTracker;
        this.chunkHeat = chunkHeat;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public NamespacedKey orbSourceKey() {
        return orbSourceKey;
    }

    public NamespacedKey orbMultKey() {
        return orbMultKey;
    }

    public NamespacedKey orbReasonTagKey() {
        return orbReasonTagKey;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason == CreatureSpawnEvent.SpawnReason.NATURAL) {
            return;
        }
        event.getEntity().getPersistentDataContainer().set(
                spawnReasonKey,
                PersistentDataType.STRING,
                reason.name()
        );
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        if (event.getDroppedExp() <= 0) {
            return;
        }
        LivingEntity entity = event.getEntity();
        MainConfig cfg = config;
        if (!cfg.isWorldEnabled(entity.getWorld().getName())) {
            return;
        }
        Player killer = entity.getKiller();
        if (killer != null && cfg.ignoreCreative()
                && (killer.getGameMode() == GameMode.CREATIVE || killer.getGameMode() == GameMode.SPECTATOR)) {
            return;
        }
        CreatureSpawnEvent.SpawnReason reason = readSpawnReason(entity);
        double reasonMult = cfg.spawnReasonMultiplier(reason);
        double entityMult = cfg.entityMultiplier(entity.getType());
        double baseMult = reasonMult * entityMult;
        String sourceKey = resolveSourceKey(entity.getType(), reason, cfg);
        boolean crowded = false;
        double crowdFactor = 1.0;
        if (cfg.crowd().enabled() && !cfg.isBoss(entity.getType())) {
            int nearby = countSameTypeNearby(entity, cfg.crowd().radius());
            if (nearby >= cfg.crowd().threshold()) {
                crowded = true;
                crowdFactor = cfg.crowd().multiplier();
            }
        }
        double heatFactor = 1.0;
        boolean hotChunk = false;
        if (cfg.chunkHeat().enabled() && !cfg.isBoss(entity.getType())) {
            Location loc = entity.getLocation();
            heatFactor = chunkHeat.recordKillAndFactor(
                    loc.getWorld().getName(),
                    loc.getBlockX() >> 4,
                    loc.getBlockZ() >> 4,
                    sourceKey
            );
            hotChunk = heatFactor < 0.99;
        }
        OrbContext context = new OrbContext(
                sourceKey,
                baseMult,
                crowded,
                hotChunk,
                heatFactor,
                crowdFactor,
                System.currentTimeMillis()
        );
        orbTracker.putDeathContext(entity.getUniqueId(), context);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOrbSpawn(EntitySpawnEvent event) {
        if (!(event.getEntity() instanceof ExperienceOrb orb)) {
            return;
        }
        MainConfig cfg = config;
        if (!cfg.isWorldEnabled(orb.getWorld().getName())) {
            return;
        }
        PersistentDataContainer pdc = orb.getPersistentDataContainer();
        UUID sourceId = orb.getSourceEntityId();
        OrbContext deathContext = orbTracker.peekDeathContext(sourceId);
        if (deathContext != null) {
            pdc.set(orbSourceKey, PersistentDataType.STRING, deathContext.sourceKey());
            pdc.set(orbMultKey, PersistentDataType.DOUBLE, deathContext.combinedOriginMultiplier());
            pdc.set(orbReasonTagKey, PersistentDataType.STRING, deathContext.reasonTag());
            return;
        }
        String key = mapOrbSpawnReason(orb.getSpawnReason());
        double mult = cfg.orbReasonMultiplier(key);
        pdc.set(orbSourceKey, PersistentDataType.STRING, key);
        pdc.set(orbMultKey, PersistentDataType.DOUBLE, mult);
        pdc.set(orbReasonTagKey, PersistentDataType.STRING, mult < 0.99 ? "source" : "normal");
    }

    private CreatureSpawnEvent.SpawnReason readSpawnReason(LivingEntity entity) {
        String raw = entity.getPersistentDataContainer().get(spawnReasonKey, PersistentDataType.STRING);
        if (raw == null) {
            return CreatureSpawnEvent.SpawnReason.NATURAL;
        }
        try {
            return CreatureSpawnEvent.SpawnReason.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return CreatureSpawnEvent.SpawnReason.NATURAL;
        }
    }

    private static int countSameTypeNearby(LivingEntity entity, double radius) {
        EntityType type = entity.getType();
        Collection<Entity> nearby = entity.getWorld().getNearbyEntities(entity.getLocation(), radius, radius, radius);
        int count = 0;
        for (Entity other : nearby) {
            if (other.getType() == type && other instanceof LivingEntity && !other.isDead()) {
                count++;
            }
        }
        return count;
    }

    private static String resolveSourceKey(EntityType type, CreatureSpawnEvent.SpawnReason reason, MainConfig cfg) {
        if (cfg.isBoss(type)) {
            return SourceKey.BOSS;
        }
        if (reason == CreatureSpawnEvent.SpawnReason.TRIAL_SPAWNER) {
            return SourceKey.TRIAL_SPAWNER;
        }
        if (reason == CreatureSpawnEvent.SpawnReason.RAID) {
            return SourceKey.RAID;
        }
        return SourceKey.entity(type.name());
    }

    private static String mapOrbSpawnReason(ExperienceOrb.SpawnReason reason) {
        if (reason == null) {
            return SourceKey.UNKNOWN;
        }
        return switch (reason) {
            case FURNACE -> SourceKey.FURNACE;
            case VILLAGER_TRADE -> SourceKey.VILLAGER_TRADE;
            case FISHING -> SourceKey.FISHING;
            case BREED -> SourceKey.BREED;
            case BLOCK_BREAK -> SourceKey.BLOCK_BREAK;
            case EXP_BOTTLE -> SourceKey.EXP_BOTTLE;
            case GRINDSTONE -> SourceKey.GRINDSTONE;
            case ENTITY_DEATH -> SourceKey.UNKNOWN;
            default -> SourceKey.UNKNOWN;
        };
    }
}
