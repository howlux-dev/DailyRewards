package dev.dailyrewards.data;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

/**
 * Хранит данные игроков в data.yml. Запись на диск идёт асинхронно,
 * чтобы не тормозить основной поток сервера.
 */
public final class DataStore {

    private final Plugin plugin;
    private final File file;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    private final Object writeLock = new Object();
    private final AtomicLong versionCounter = new AtomicLong();
    private long lastWrittenVersion;

    public DataStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        cache.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                long last = yaml.getLong(key + ".last-claim-day", PlayerData.NEVER);
                int streak = yaml.getInt(key + ".streak", 0);
                cache.put(id, new PlayerData(last, streak));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Пропущена некорректная запись в data.yml: " + key);
            }
        }
    }

    public PlayerData get(UUID id) {
        return cache.getOrDefault(id, PlayerData.EMPTY);
    }

    public void set(UUID id, PlayerData data) {
        cache.put(id, data);
        saveAsync();
    }

    public void reset(UUID id) {
        cache.remove(id);
        saveAsync();
    }

    public void saveAsync() {
        String snapshot = serialize();
        long version = versionCounter.incrementAndGet();
        Bukkit.getAsyncScheduler().runNow(plugin, task -> write(snapshot, version));
    }

    public void saveSync() {
        write(serialize(), versionCounter.incrementAndGet());
    }

    private String serialize() {
        YamlConfiguration yaml = new YamlConfiguration();
        cache.forEach((id, data) -> {
            yaml.set(id + ".last-claim-day", data.lastClaimDay());
            yaml.set(id + ".streak", data.streak());
        });
        return yaml.saveToString();
    }

    private void write(String content, long version) {
        synchronized (writeLock) {
            // Асинхронные задачи могут выполниться не по порядку: старый снимок не должен затереть новый.
            if (version <= lastWrittenVersion) {
                return;
            }
            lastWrittenVersion = version;
            try {
                Files.createDirectories(file.getParentFile().toPath());
                File tmp = new File(file.getParentFile(), "data.yml.tmp");
                Files.writeString(tmp.toPath(), content, StandardCharsets.UTF_8);
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Не удалось сохранить data.yml", e);
            }
        }
    }
}
