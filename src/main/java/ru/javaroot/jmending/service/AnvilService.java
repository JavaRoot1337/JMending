package ru.javaroot.jmending.service;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.Repairable;
import ru.javaroot.jmending.config.MainConfig;

public final class AnvilService {

    private final CatalystService catalysts;
    private volatile MainConfig config;

    public AnvilService(MainConfig config, CatalystService catalysts) {
        this.config = config;
        this.catalysts = catalysts;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public RepairPlan planCatalystRepair(ItemStack left, ItemStack right) {
        if (!catalysts.enabled() || left == null || right == null) {
            return null;
        }
        if (left.getType().isAir() || !catalysts.isCatalyst(right)) {
            return null;
        }
        if (!(left.getItemMeta() instanceof Damageable dmgMeta)) {
            return null;
        }
        int currentDamage = dmgMeta.getDamage();
        if (currentDamage <= 0) {
            return null;
        }
        int maxDurability = resolveMaxDurability(left, dmgMeta);
        if (maxDurability <= 0) {
            return null;
        }
        MainConfig.AnvilSettings settings = config.anvil();
        int restore = Math.max(1, (int) Math.ceil(maxDurability * settings.catalystRepairPercent()));
        ItemStack result = left.clone();
        ItemMeta meta = result.getItemMeta();
        if (!(meta instanceof Damageable resultDmg)) {
            return null;
        }
        resultDmg.setDamage(Math.max(0, currentDamage - restore));
        if (settings.resetPenaltyOnMaterialRepair() && resultDmg instanceof Repairable repairable) {
            repairable.setRepairCost(0);
        }
        result.setItemMeta(resultDmg);
        return new RepairPlan(result, settings.catalystRepairCost(), true);
    }

    public RepairPlan adjustMaterialRepair(ItemStack left, ItemStack right, ItemStack vanillaResult, int currentCost) {
        MainConfig.AnvilSettings settings = config.anvil();
        if (!settings.preventTooExpensive() || left == null || right == null || vanillaResult == null) {
            return null;
        }
        if (vanillaResult.getType().isAir() || catalysts.isCatalyst(right)) {
            return null;
        }
        if (left.getType() == right.getType()) {
            return null;
        }
        if (!(left.getItemMeta() instanceof Damageable leftDmg) || leftDmg.getDamage() <= 0) {
            return null;
        }
        if (!(vanillaResult.getItemMeta() instanceof Damageable outDmg) || outDmg.getDamage() >= leftDmg.getDamage()) {
            return null;
        }
        if (right.getType().name().endsWith("BOOK")) {
            return null;
        }
        int cappedCost = Math.min(currentCost, settings.maxMaterialRepairCost());
        ItemStack adjusted = vanillaResult.clone();
        if (settings.resetPenaltyOnMaterialRepair() && adjusted.getItemMeta() instanceof Repairable repairable) {
            repairable.setRepairCost(Math.min(repairable.getRepairCost(), settings.maxMaterialRepairCost()));
            adjusted.setItemMeta(repairable);
        }
        return new RepairPlan(adjusted, Math.max(1, cappedCost), false);
    }

    private static int resolveMaxDurability(ItemStack item, Damageable meta) {
        if (meta.hasMaxDamage()) {
            return meta.getMaxDamage();
        }
        return item.getType().getMaxDurability();
    }

    public record RepairPlan(ItemStack result, int costLevels, boolean catalystUsed) {
    }
}
