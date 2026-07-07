package com.combatutils.util;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Persists per-player kill/death counts (combat-stats.yml). */
public final class CombatStatsStore {

    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<UUID, int[]> stats = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();

    public CombatStatsStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "combat-stats.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        for (String key : data.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                int kills = data.getInt(key + ".kills");
                int deaths = data.getInt(key + ".deaths");
                stats.put(uuid, new int[]{kills, deaths});
                names.put(uuid, data.getString(key + ".name", key));
            } catch (IllegalArgumentException ignored) {
                // Not a valid UUID entry, skip it.
            }
        }
    }

    public void recordKill(UUID uuid, String name) {
        int[] entry = stats.computeIfAbsent(uuid, k -> new int[2]);
        entry[0]++;
        names.put(uuid, name);
        persist(uuid);
    }

    public void recordDeath(UUID uuid, String name) {
        int[] entry = stats.computeIfAbsent(uuid, k -> new int[2]);
        entry[1]++;
        names.put(uuid, name);
        persist(uuid);
    }

    public int getKills(UUID uuid) {
        int[] entry = stats.get(uuid);
        return entry == null ? 0 : entry[0];
    }

    public int getDeaths(UUID uuid) {
        int[] entry = stats.get(uuid);
        return entry == null ? 0 : entry[1];
    }

    public double getKdr(UUID uuid) {
        int kills = getKills(uuid);
        int deaths = getDeaths(uuid);
        return deaths == 0 ? kills : (double) kills / deaths;
    }

    public String getName(UUID uuid) {
        return names.getOrDefault(uuid, uuid.toString());
    }

    public List<UUID> topByKills(int limit) {
        return stats.entrySet().stream()
                .sorted(Comparator.<Map.Entry<UUID, int[]>>comparingInt(e -> e.getValue()[0]).reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private void persist(UUID uuid) {
        int[] entry = stats.get(uuid);
        data.set(uuid.toString() + ".kills", entry[0]);
        data.set(uuid.toString() + ".deaths", entry[1]);
        data.set(uuid.toString() + ".name", names.get(uuid));
        save();
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save combat-stats.yml: " + e.getMessage());
        }
    }
}
