package dev.dailyrewards;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/** /daily, /daily reload, /daily reset <игрок> */
public final class DailyCommand implements TabExecutor {

    private static final String ADMIN = "dailyrewards.admin";

    private final DailyRewardsPlugin plugin;

    public DailyCommand(DailyRewardsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        var settings = plugin.settings();

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(settings.message("players-only"));
                return true;
            }
            if (!player.hasPermission("dailyrewards.use")) {
                player.sendMessage(settings.message("no-permission"));
                return true;
            }
            plugin.openMenu(player);
            return true;
        }

        if (!sender.hasPermission(ADMIN)) {
            sender.sendMessage(settings.message("no-permission"));
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadSettings();
                sender.sendMessage(plugin.settings().message("reloaded"));
            }
            case "reset" -> {
                if (args.length < 2) {
                    return false;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
                if (target == null) {
                    sender.sendMessage(settings.message("player-not-found"));
                    return true;
                }
                plugin.store().reset(target.getUniqueId());
                sender.sendMessage(settings.message("reset",
                        Placeholder.unparsed("player", target.getName() != null ? target.getName() : args[1])));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(List.of("reload", "reset"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }
}
