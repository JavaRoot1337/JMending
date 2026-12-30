package ru.javaroot.jmending.list;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import ru.javaroot.jmending.model.VillagerMode;
import ru.javaroot.jmending.service.VillagerService;

public final class VillagerTradeList implements Listener {

    private final VillagerService villagers;

    public VillagerTradeList(VillagerService villagers) {
        this.villagers = villagers;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAcquireTrade(VillagerAcquireTradeEvent event) {
        if (villagers.mode() == VillagerMode.KEEP) {
            return;
        }
        MerchantRecipe original = event.getRecipe();
        MerchantRecipe updated = villagers.transformRecipe(original);
        if (updated == null) {
            event.setCancelled(true);
            return;
        }
        if (updated != original) {
            event.setRecipe(updated);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMerchantOpen(InventoryOpenEvent event) {
        if (villagers.mode() == VillagerMode.KEEP) {
            return;
        }
        if (!(event.getInventory() instanceof MerchantInventory merchantInventory)) {
            return;
        }
        Merchant merchant = merchantInventory.getMerchant();
        villagers.sanitizeMerchant(merchant);
    }
}
