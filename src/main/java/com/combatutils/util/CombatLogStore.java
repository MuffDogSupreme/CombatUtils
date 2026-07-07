package com.combatutils.util;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Persists players who combat-logged (disconnected while tagged) so they can
 * be punished on their next join, even across server restarts.
 */
public final class CombatLogStore {

    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Set<UUID> pending = new HashSet<>();

    public CombatLogStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "combatlog.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        for (String key : data.getKeys(false)) {
            try {
                pending.add(UUID.fromString(key));
            } catch (IllegalArgumentException ignored) {
                // Not a valid UUID entry, skip it.
            }
        }
    }

    public boolean isPending(UUID uuid) {
        return pending.contains(uuid);
    }

    public void markPending(UUID uuid, String playerName) {
        pending.add(uuid);
        data.set(uuid.toString() + ".name", playerName);
        data.set(uuid.toString() + ".logged-at", System.currentTimeMillis());
        save();
    }

    public void clearPending(UUID uuid) {
        pending.remove(uuid);
        data.set(uuid.toString(), null);
        save();
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save combatlog.yml: " + e.getMessage());
        }
    }
}
