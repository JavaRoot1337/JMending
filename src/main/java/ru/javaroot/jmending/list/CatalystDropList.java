package ru.javaroot.jmending.list;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Raider;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.LootGenerateEvent;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.service.CatalystService;

import java.util.concurrent.ThreadLocalRandom;

public final class CatalystDropList implements Listener {

    private final CatalystService catalysts;
    private volatile MainConfig config;

    public CatalystDropList(MainConfig config, CatalystService catalysts) {
        this.config = config;
        this.catalysts = catalysts;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!catalysts.enabled()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();
        if (killer == null) {
            return;
        }
        MainConfig cfg = config;
        if (!cfg.isWorldEnabled(entity.getWorld().getName())) {
            return;
        }
        if (cfg.isBoss(entity.getType())) {
            if (roll(catalysts.bossDropChance())) {
                event.getDrops().add(catalysts.create(1));
            }
            return;
        }
        if (entity instanceof Raider raider && raider.isPatrolLeader()) {
            if (roll(catalysts.raidDropChance())) {
                event.getDrops().add(catalysts.create(1));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLootGenerate(LootGenerateEvent event) {
        if (!catalysts.enabled()) {
            return;
        }
        if (!config.isWorldEnabled(event.getWorld().getName())) {
            return;
        }
        String tableKey = event.getLootTable().getKey().getKey().toLowerCase();
        if (tableKey.contains("trial_chambers") || tableKey.contains("ancient_city") || tableKey.contains("bastion_treasure")) {
            if (roll(catalysts.trialDropChance())) {
                event.getLoot().add(catalysts.create(1));
            }
        }
    }

    private static boolean roll(double chance) {
        if (chance <= 0.0) {
            return false;
        }
        if (chance >= 1.0) {
            return true;
        }
        return ThreadLocalRandom.current().nextDouble() < chance;
    }
}
