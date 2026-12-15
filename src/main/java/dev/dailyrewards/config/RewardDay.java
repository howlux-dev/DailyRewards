package dev.dailyrewards.config;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Награда за один день цикла. */
public record RewardDay(
        int day,
        Material icon,
        String name,
        List<String> lore,
        List<ItemStack> items,
        List<String> commands
) {
}
