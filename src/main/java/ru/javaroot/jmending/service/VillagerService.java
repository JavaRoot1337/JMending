package ru.javaroot.jmending.service;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.VillagerMode;

import java.util.ArrayList;
import java.util.List;

public final class VillagerService {

    private volatile MainConfig config;

    public VillagerService(MainConfig config) {
        this.config = config;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public VillagerMode mode() {
        return config.villager().mode();
    }

    public boolean isMendingBook(ItemStack item) {
        if (item == null || item.getType() != Material.ENCHANTED_BOOK) {
            return false;
        }
        if (!(item.getItemMeta() instanceof EnchantmentStorageMeta storage)) {
            return false;
        }
        return storage.hasStoredEnchant(Enchantment.MENDING);
    }

    public MerchantRecipe transformRecipe(MerchantRecipe recipe) {
        if (recipe == null || !isMendingBook(recipe.getResult())) {
            return recipe;
        }
        VillagerMode mode = config.villager().mode();
        if (mode == VillagerMode.KEEP) {
            return recipe;
        }
        if (mode == VillagerMode.REMOVE) {
            return null;
        }
        MerchantRecipe updated = new MerchantRecipe(
                recipe.getResult().clone(),
                recipe.getUses(),
                recipe.getMaxUses(),
                recipe.hasExperienceReward(),
                recipe.getVillagerExperience(),
                recipe.getPriceMultiplier(),
                recipe.getDemand(),
                recipe.getSpecialPrice(),
                recipe.shouldIgnoreDiscounts()
        );
        List<ItemStack> ingredients = new ArrayList<>();
        int minEmeralds = config.villager().rareEmeraldCost();
        boolean foundEmerald = false;
        for (ItemStack ingredient : recipe.getIngredients()) {
            if (ingredient != null && ingredient.getType() == Material.EMERALD) {
                ItemStack copy = ingredient.clone();
                copy.setAmount(Math.max(copy.getAmount(), minEmeralds));
                ingredients.add(copy);
                foundEmerald = true;
            } else if (ingredient != null) {
                ingredients.add(ingredient.clone());
            }
        }
        if (!foundEmerald) {
            ingredients.add(new ItemStack(Material.EMERALD, minEmeralds));
        }
        updated.setIngredients(ingredients);
        return updated;
    }

    public void sanitizeMerchant(Merchant merchant) {
        VillagerMode mode = config.villager().mode();
        if (mode == VillagerMode.KEEP) {
            return;
        }
        List<MerchantRecipe> current = merchant.getRecipes();
        List<MerchantRecipe> next = new ArrayList<>(current.size());
        boolean changed = false;
        for (MerchantRecipe recipe : current) {
            MerchantRecipe transformed = transformRecipe(recipe);
            if (transformed == null) {
                changed = true;
                continue;
            }
            if (transformed != recipe) {
                changed = true;
            }
            next.add(transformed);
        }
        if (changed) {
            merchant.setRecipes(next);
        }
    }
}
