package dev.dailyrewards.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/** Прочитанный и проверенный config.yml. */
public final class Settings {

    public static final int MAX_DAYS = 28;
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final ZoneId zone;
    private final boolean resetOnMiss;
    private final boolean joinReminder;
    private final String guiTitle;
    private final Material filler;
    private final Material claimedMaterial;
    private final Material lockedMaterial;
    private final List<RewardDay> days;
    private final ConfigurationSection messages;

    public Settings(FileConfiguration cfg, Logger log) {
        this.zone = parseZone(cfg.getString("timezone", "Europe/Moscow"), log);
        this.resetOnMiss = cfg.getBoolean("reset-streak-on-miss", true);
        this.joinReminder = cfg.getBoolean("join-reminder", true);
        this.guiTitle = cfg.getString("gui.title", "Ежедневные награды");
        this.filler = material(cfg.getString("gui.filler"), Material.BLACK_STAINED_GLASS_PANE, log);
        this.claimedMaterial = material(cfg.getString("gui.claimed-material"), Material.LIME_DYE, log);
        this.lockedMaterial = material(cfg.getString("gui.locked-material"), Material.GRAY_DYE, log);
        this.days = parseDays(cfg.getConfigurationSection("days"), log);
        ConfigurationSection msg = cfg.getConfigurationSection("messages");
        this.messages = msg != null ? msg : cfg.createSection("messages");
    }

    private static ZoneId parseZone(String id, Logger log) {
        try {
            return ZoneId.of(id);
        } catch (DateTimeException e) {
            log.warning("Неизвестный часовой пояс '" + id + "', используется Europe/Moscow");
            return ZoneId.of("Europe/Moscow");
        }
    }

    private static Material material(String name, Material fallback, Logger log) {
        if (name == null) {
            return fallback;
        }
        Material m = Material.matchMaterial(name);
        if (m == null || !m.isItem()) {
            log.warning("Неизвестный предмет '" + name + "', используется " + fallback);
            return fallback;
        }
        return m;
    }

    private static List<RewardDay> parseDays(ConfigurationSection section, Logger log) {
        List<RewardDay> result = new ArrayList<>();
        if (section == null) {
            log.severe("В config.yml нет раздела days: награды не настроены.");
            return result;
        }
        for (int day = 1; day <= MAX_DAYS; day++) {
            ConfigurationSection d = section.getConfigurationSection(String.valueOf(day));
            if (d == null) {
                break; // дни должны идти подряд: 1, 2, 3...
            }
            List<ItemStack> items = new ArrayList<>();
            for (String raw : d.getStringList("items")) {
                ItemStack item = parseItem(raw, day, log);
                if (item != null) {
                    items.add(item);
                }
            }
            result.add(new RewardDay(
                    day,
                    material(d.getString("icon"), Material.CHEST, log),
                    d.getString("name", "День " + day),
                    d.getStringList("lore"),
                    items,
                    d.getStringList("commands")));
        }
        if (section.getKeys(false).size() > result.size()) {
            log.warning("Часть дней в config.yml пропущена: дни должны идти подряд с 1, максимум " + MAX_DAYS + ".");
        }
        return result;
    }

    private static ItemStack parseItem(String raw, int day, Logger log) {
        String[] parts = raw.split(":");
        Material m = Material.matchMaterial(parts[0].trim());
        if (m == null || !m.isItem()) {
            log.warning("День " + day + ": неизвестный предмет '" + raw + "'");
            return null;
        }
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Math.max(1, Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException e) {
                log.warning("День " + day + ": неверное количество в '" + raw + "'");
            }
        }
        return new ItemStack(m, amount);
    }

    /** Текст из config.yml с отключённым курсивом (Minecraft по умолчанию делает лор курсивом). */
    public static Component text(String miniMessage, TagResolver... resolvers) {
        return MM.deserialize(miniMessage, resolvers).decoration(TextDecoration.ITALIC, false);
    }

    public Component message(String key, TagResolver... resolvers) {
        String prefix = messages.getString("prefix", "");
        return MM.deserialize(prefix + messages.getString(key, key), resolvers);
    }

    public Component rawMessage(String key) {
        return text(messages.getString(key, key));
    }

    public long today() {
        return LocalDate.now(zone).toEpochDay();
    }

    public boolean resetOnMiss() {
        return resetOnMiss;
    }

    public boolean joinReminder() {
        return joinReminder;
    }

    public Component guiTitle() {
        return MM.deserialize(guiTitle);
    }

    public Material filler() {
        return filler;
    }

    public Material claimedMaterial() {
        return claimedMaterial;
    }

    public Material lockedMaterial() {
        return lockedMaterial;
    }

    public List<RewardDay> days() {
        return days;
    }

    public int cycleLength() {
        return days.size();
    }
}
