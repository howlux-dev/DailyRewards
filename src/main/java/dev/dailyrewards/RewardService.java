package dev.dailyrewards;

import dev.dailyrewards.config.RewardDay;
import dev.dailyrewards.config.Settings;
import dev.dailyrewards.data.DataStore;
import dev.dailyrewards.data.PlayerData;
import dev.dailyrewards.data.StreakCalculator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.function.Supplier;

/** Выдача награды: проверка, предметы, команды, сохранение серии. */
public final class RewardService {

    public enum ClaimResult { CLAIMED, ALREADY_CLAIMED, NOT_CONFIGURED }

    private final Supplier<Settings> settings;
    private final DataStore store;

    public RewardService(Supplier<Settings> settings, DataStore store) {
        this.settings = settings;
        this.store = store;
    }

    public boolean canClaim(Player player) {
        Settings s = settings.get();
        return s.cycleLength() > 0 && !StreakCalculator.claimedToday(store.get(player.getUniqueId()), s.today());
    }

    public ClaimResult claim(Player player) {
        Settings s = settings.get();
        if (s.cycleLength() == 0) {
            return ClaimResult.NOT_CONFIGURED;
        }
        long today = s.today();
        PlayerData data = store.get(player.getUniqueId());
        if (StreakCalculator.claimedToday(data, today)) {
            player.sendMessage(s.message("already-claimed"));
            return ClaimResult.ALREADY_CLAIMED;
        }

        int streak = StreakCalculator.nextStreak(data, today, s.resetOnMiss());
        int day = StreakCalculator.cycleDay(streak, s.cycleLength());
        RewardDay reward = s.days().get(day - 1);

        // Сначала сохраняем, потом выдаём: повторный клик не даст награду дважды.
        store.set(player.getUniqueId(), new PlayerData(today, streak));

        boolean dropped = false;
        for (ItemStack item : reward.items()) {
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(item.clone());
            for (ItemStack rest : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
                dropped = true;
            }
        }
        for (String command : reward.commands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
        }

        player.sendMessage(s.message("claimed",
                Placeholder.unparsed("day", String.valueOf(day)),
                Placeholder.unparsed("streak", String.valueOf(streak))));
        if (dropped) {
            player.sendMessage(s.message("inventory-full"));
        }
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        return ClaimResult.CLAIMED;
    }
}
