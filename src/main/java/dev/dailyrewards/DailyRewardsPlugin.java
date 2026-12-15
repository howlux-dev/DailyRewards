package dev.dailyrewards;

import dev.dailyrewards.config.Settings;
import dev.dailyrewards.data.DataStore;
import dev.dailyrewards.gui.MenuListener;
import dev.dailyrewards.gui.RewardsMenu;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class DailyRewardsPlugin extends JavaPlugin implements Listener {

    private volatile Settings settings;
    private DataStore store;
    private RewardService rewards;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();

        store = new DataStore(this);
        store.load();
        rewards = new RewardService(this::settings, store);

        PluginCommand daily = getCommand("daily");
        if (daily != null) {
            DailyCommand executor = new DailyCommand(this);
            daily.setExecutor(executor);
            daily.setTabCompleter(executor);
        }
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("Загружено дней наград: " + settings.cycleLength());
    }

    @Override
    public void onDisable() {
        if (store != null) {
            store.saveSync();
        }
    }

    public void reloadSettings() {
        reloadConfig();
        settings = new Settings(getConfig(), getLogger());
    }

    public void openMenu(Player player) {
        player.openInventory(new RewardsMenu(settings, store.get(player.getUniqueId())).getInventory());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (settings.joinReminder() && player.hasPermission("dailyrewards.use") && rewards.canClaim(player)) {
            // Небольшая задержка, чтобы сообщение не потерялось среди приветствий сервера.
            player.getScheduler().runDelayed(this,
                    task -> player.sendMessage(settings.message("join-reminder")), null, 40L);
        }
    }

    public Settings settings() {
        return settings;
    }

    public DataStore store() {
        return store;
    }

    public RewardService rewards() {
        return rewards;
    }
}
