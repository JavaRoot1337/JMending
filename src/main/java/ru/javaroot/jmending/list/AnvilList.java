package ru.javaroot.jmending.list;

import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;
import ru.javaroot.jmending.platform.TaskRunner;
import ru.javaroot.jmending.service.AnvilService;
import ru.javaroot.jmending.service.CatalystService;

import java.util.Map;

public final class AnvilList implements Listener {

    private final AnvilService anvil;
    private final CatalystService catalysts;
    private final TaskRunner tasks;

    public AnvilList(AnvilService anvil, CatalystService catalysts, TaskRunner tasks) {
        this.anvil = anvil;
        this.catalysts = catalysts;
        this.tasks = tasks;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);
        AnvilView view = event.getView();

        AnvilService.RepairPlan catalystPlan = anvil.planCatalystRepair(left, right);
        if (catalystPlan != null) {
            event.setResult(catalystPlan.result());
            int cost = catalystPlan.costLevels();
            view.setMaximumRepairCost(Math.max(40, cost));
            view.setRepairCost(cost);
            if (event.getView().getPlayer() instanceof Player player) {
                tasks.runAtEntityLater(player, () -> {
                    if (player.getOpenInventory() == view) {
                        view.setRepairCost(cost);
                    }
                }, 1L);
            }
            return;
        }
        if (catalysts.isCatalyst(right) || catalysts.isCatalyst(left)) {
            event.setResult(null);
            return;
        }

        AnvilService.RepairPlan materialPlan = anvil.adjustMaterialRepair(left, right, event.getResult(), view.getRepairCost());
        if (materialPlan != null) {
            event.setResult(materialPlan.result());
            int cost = materialPlan.costLevels();
            view.setMaximumRepairCost(Math.max(40, cost));
            view.setRepairCost(cost);
            if (event.getView().getPlayer() instanceof Player player) {
                tasks.runAtEntityLater(player, () -> {
                    if (player.getOpenInventory() == view) {
                        view.setRepairCost(cost);
                    }
                }, 1L);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAnvilClick(InventoryClickEvent event) {
        if (event.getInventory().getType() != InventoryType.ANVIL) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getRawSlot() != 2) {
            return;
        }
        if (!(event.getInventory() instanceof AnvilInventory inv)) {
            return;
        }
        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);
        AnvilService.RepairPlan plan = anvil.planCatalystRepair(left, right);
        if (plan == null) {
            return;
        }
        event.setCancelled(true);
        if (event.getClick() == ClickType.DOUBLE_CLICK || event.getClick() == ClickType.SWAP_OFFHAND) {
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE && player.getLevel() < plan.costLevels()) {
            return;
        }
        ItemStack cursor = event.getCursor();
        boolean shift = event.isShiftClick();
        if (!shift && event.getClick() != ClickType.NUMBER_KEY && cursor != null && !cursor.getType().isAir()) {
            return;
        }
        if (event.getClick() == ClickType.NUMBER_KEY) {
            int hotbar = event.getHotbarButton();
            ItemStack target = player.getInventory().getItem(hotbar);
            if (target != null && !target.getType().isAir()) {
                return;
            }
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            player.setLevel(Math.max(0, player.getLevel() - plan.costLevels()));
        }
        inv.setItem(0, null);
        if (right != null) {
            if (right.getAmount() <= 1) {
                inv.setItem(1, null);
            } else {
                ItemStack remain = right.clone();
                remain.setAmount(right.getAmount() - 1);
                inv.setItem(1, remain);
            }
        }
        inv.setItem(2, null);
        ItemStack output = plan.result().clone();
        if (shift) {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(output);
            for (ItemStack extra : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), extra);
            }
        } else if (event.getClick() == ClickType.NUMBER_KEY) {
            player.getInventory().setItem(event.getHotbarButton(), output);
        } else {
            event.getView().setCursor(output);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.9f, 1.0f);
    }
}
