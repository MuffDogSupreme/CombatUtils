package com.combatutils.util;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Persists bounties placed on players (bounties.yml). */
public final class BountyStore {

    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<UUID, Double> bounties = new LinkedHashMap<>();
    private final Map<UUID, String> names = new HashMap<>();

    public BountyStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bounties.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        for (String key : data.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                bounties.put(uuid, data.getDouble(key + ".amount"));
                names.put(uuid, data.getString(key + ".name", key));
            } catch (IllegalArgumentException ignored) {
                // Not a valid UUID entry, skip it.
            }
        }
    }

    /** Adds to any existing bounty on this player and returns the new total. */
    public double addBounty(UUID uuid, String name, double amount) {
        double newTotal = bounties.merge(uuid, amount, Double::sum);
        names.put(uuid, name);
        persist(uuid);
        return newTotal;
    }

    public double getBounty(UUID uuid) {
        return bounties.getOrDefault(uuid, 0.0);
    }

    /** Removes the bounty entirely and returns the amount that was on it. */
    public double clearBounty(UUID uuid) {
        Double removed = bounties.remove(uuid);
        names.remove(uuid);
        data.set(uuid.toString(), null);
        save();
        return removed == null ? 0.0 : removed;
    }

    public Map<UUID, Double> getAllBounties() {
        return Collections.unmodifiableMap(bounties);
    }

    public String getName(UUID uuid) {
        return names.getOrDefault(uuid, uuid.toString());
    }

    private void persist(UUID uuid) {
        data.set(uuid.toString() + ".amount", bounties.get(uuid));
        data.set(uuid.toString() + ".name", names.get(uuid));
        save();
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save bounties.yml: " + e.getMessage());
        }
    }
}
