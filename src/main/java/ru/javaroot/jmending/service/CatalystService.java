package ru.javaroot.jmending.service;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.text.TextFormatter;

import java.util.ArrayList;
import java.util.List;

public final class CatalystService {

    private final NamespacedKey catalystKey;
    private volatile MainConfig config;

    public CatalystService(JavaPlugin plug, MainConfig config) {
        this.catalystKey = new NamespacedKey(plug, "catalyst");
        this.config = config;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    public ItemStack create(int amount) {
        MainConfig.CatalystSettings settings = config.catalyst();
        ItemStack stack = new ItemStack(settings.material(), Math.max(1, Math.min(64, amount)));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(TextFormatter.format(settings.name()));
            List<Component> lore = new ArrayList<>();
            for (String line : settings.lore()) {
                lore.add(TextFormatter.format(line));
            }
            meta.lore(lore);
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.getPersistentDataContainer().set(catalystKey, PersistentDataType.BYTE, (byte) 1);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public boolean isCatalyst(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return false;
        }
        Byte tag = meta.getPersistentDataContainer().get(catalystKey, PersistentDataType.BYTE);
        return tag != null && tag == (byte) 1;
    }

    public boolean enabled() {
        return config.catalyst().enabled();
    }

    public double bossDropChance() {
        return config.catalyst().bossDropChance();
    }

    public double raidDropChance() {
        return config.catalyst().raidDropChance();
    }

    public double trialDropChance() {
        return config.catalyst().trialDropChance();
    }
}
