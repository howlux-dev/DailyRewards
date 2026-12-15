package dev.dailyrewards.gui;

import dev.dailyrewards.config.RewardDay;
import dev.dailyrewards.config.Settings;
import dev.dailyrewards.data.PlayerData;
import dev.dailyrewards.data.StreakCalculator;
import dev.dailyrewards.data.StreakCalculator.DayState;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Меню наград. Дни раскладываются по 7 в ряд с рамкой вокруг.
 * Свой InventoryHolder позволяет надёжно отличить это меню от чужих.
 */
public final class RewardsMenu implements InventoryHolder {

    private static final int PER_ROW = 7;

    private final Inventory inventory;
    private final Map<Integer, Integer> slotToDay = new HashMap<>();

    public RewardsMenu(Settings settings, PlayerData data) {
        int count = settings.cycleLength();
        int contentRows = Math.max(1, (count + PER_ROW - 1) / PER_ROW);
        int size = (contentRows + 2) * 9;
        this.inventory = Bukkit.createInventory(this, size, settings.guiTitle());

        ItemStack filler = named(settings.filler(), Component.empty(), List.of());
        for (int i = 0; i < size; i++) {
            inventory.setItem(i, filler);
        }

        long today = settings.today();
        for (RewardDay reward : settings.days()) {
            int index = reward.day() - 1;
            int slot = 9 * (1 + index / PER_ROW) + 1 + index % PER_ROW;
            DayState state = StreakCalculator.stateOf(reward.day(), data, today, settings.resetOnMiss(), count);
            inventory.setItem(slot, icon(settings, reward, state));
            slotToDay.put(slot, reward.day());
        }
    }

    private static ItemStack icon(Settings settings, RewardDay reward, DayState state) {
        Material material = switch (state) {
            case AVAILABLE -> reward.icon();
            case CLAIMED -> settings.claimedMaterial();
            case LOCKED -> settings.lockedMaterial();
        };
        List<Component> lore = new ArrayList<>();
        for (String line : reward.lore()) {
            lore.add(Settings.text(line));
        }
        lore.add(Component.empty());
        lore.add(settings.rawMessage(switch (state) {
            case AVAILABLE -> "lore-available";
            case CLAIMED -> "lore-claimed";
            case LOCKED -> "lore-locked";
        }));

        ItemStack item = named(material, Settings.text(reward.name()), lore);
        if (state == DayState.AVAILABLE) {
            item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        }
        return item;
    }

    private static ItemStack named(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /** День награды в этом слоте, или -1, если это рамка. */
    public int dayAt(int slot) {
        return slotToDay.getOrDefault(slot, -1);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
