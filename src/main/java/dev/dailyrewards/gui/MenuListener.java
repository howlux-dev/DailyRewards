package dev.dailyrewards.gui;

import dev.dailyrewards.DailyRewardsPlugin;
import dev.dailyrewards.RewardService.ClaimResult;
import dev.dailyrewards.data.StreakCalculator;
import dev.dailyrewards.data.StreakCalculator.DayState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Запрещает вынимать предметы из меню и обрабатывает клик по награде. */
public final class MenuListener implements Listener {

    private final DailyRewardsPlugin plugin;

    public MenuListener(DailyRewardsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof RewardsMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != event.getInventory()) {
            return; // клик по своему инвентарю внизу
        }
        int day = menu.dayAt(event.getRawSlot());
        if (day < 0) {
            return;
        }

        var settings = plugin.settings();
        var data = plugin.store().get(player.getUniqueId());
        DayState state = StreakCalculator.stateOf(day, data, settings.today(), settings.resetOnMiss(), settings.cycleLength());
        switch (state) {
            case AVAILABLE -> {
                if (plugin.rewards().claim(player) == ClaimResult.CLAIMED) {
                    // Перерисовать меню на следующем тике: открывать инвентарь прямо из клика небезопасно.
                    player.getScheduler().run(plugin, task -> plugin.openMenu(player), null);
                }
            }
            case CLAIMED -> player.sendMessage(settings.message("already-claimed"));
            case LOCKED -> player.sendMessage(settings.message("not-today"));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof RewardsMenu) {
            event.setCancelled(true);
        }
    }
}
