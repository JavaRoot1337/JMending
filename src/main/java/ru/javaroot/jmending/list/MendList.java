package ru.javaroot.jmending.list;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemMendEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.MendResult;
import ru.javaroot.jmending.model.SourceKey;
import ru.javaroot.jmending.service.FeedbackService;
import ru.javaroot.jmending.service.MendService;

public final class MendList implements Listener {

    private final NamespacedKey orbSourceKey;
    private final NamespacedKey orbMultKey;
    private final NamespacedKey orbReasonTagKey;
    private final MendService mendService;
    private final FeedbackService feedback;
    private volatile MainConfig config;

    public MendList(
            MainConfig config,
            NamespacedKey orbSourceKey,
            NamespacedKey orbMultKey,
            NamespacedKey orbReasonTagKey,
            MendService mendService,
            FeedbackService feedback
    ) {
        this.config = config;
        this.orbSourceKey = orbSourceKey;
        this.orbMultKey = orbMultKey;
        this.orbReasonTagKey = orbReasonTagKey;
        this.mendService = mendService;
        this.feedback = feedback;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemMend(PlayerItemMendEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("jmending.bypass")) {
            return;
        }
        MainConfig cfg = config;
        if (!cfg.isWorldEnabled(player.getWorld().getName())) {
            return;
        }
        ItemStack item = event.getItem();
        if (!(item.getItemMeta() instanceof Damageable dmgMeta)) {
            return;
        }
        int itemDamage = dmgMeta.getDamage();
        if (itemDamage <= 0) {
            return;
        }
        ExperienceOrb orb = event.getExperienceOrb();
        PersistentDataContainer pdc = orb.getPersistentDataContainer();
        String sourceKey = pdc.get(orbSourceKey, PersistentDataType.STRING);
        if (sourceKey == null) {
            sourceKey = SourceKey.UNKNOWN;
        }
        Double originRaw = pdc.get(orbMultKey, PersistentDataType.DOUBLE);
        double originMult = originRaw == null || !Double.isFinite(originRaw)
                ? cfg.orbReasonMultiplier(sourceKey)
                : originRaw;
        String reasonTag = pdc.get(orbReasonTagKey, PersistentDataType.STRING);
        EquipmentSlot slot = event.getSlot();
        String slotName = slot == null ? "MAIN" : slot.name();

        MendResult result = mendService.process(
                player.getUniqueId(),
                slotName,
                sourceKey,
                originMult,
                reasonTag,
                event.getRepairAmount(),
                itemDamage,
                orb.getExperience()
        );
        event.setRepairAmount(Math.min(itemDamage, Math.max(0, result.appliedRepair())));
        if (cfg.consumeFullOrb()) {
            orb.setExperience(0);
        }
        feedback.notifyMend(player, result);
    }
}
