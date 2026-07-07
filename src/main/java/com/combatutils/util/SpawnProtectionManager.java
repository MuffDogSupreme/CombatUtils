package com.combatutils.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks temporary post-respawn damage immunity and messages the player when it starts/ends. */
public final class SpawnProtectionManager {

    private final JavaPlugin plugin;
    private final Map<UUID, Long> protectedUntil = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();

    public SpawnProtectionManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void protect(Player player, long durationMillis, Runnable onNaturalExpiry) {
        UUID uuid = player.getUniqueId();
        protectedUntil.put(uuid, System.currentTimeMillis() + durationMillis);

        BukkitTask existing = expiryTasks.remove(uuid);
        if (existing != null) {
            existing.cancel();
        }

        long ticks = Math.max(1, durationMillis / 50L);
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            expiryTasks.remove(uuid);
            if (protectedUntil.remove(uuid) != null && onNaturalExpiry != null) {
                onNaturalExpiry.run();
            }
        }, ticks);
        expiryTasks.put(uuid, task);
    }

    public boolean isProtected(UUID uuid) {
        Long until = protectedUntil.get(uuid);
        if (until == null) {
            return false;
        }
        if (System.currentTimeMillis() > until) {
            protectedUntil.remove(uuid);
            return false;
        }
        return true;
    }

    /** Removes protection early (e.g. the player chose to attack someone) and returns whether it was active. */
    public boolean forfeit(UUID uuid) {
        boolean wasProtected = protectedUntil.remove(uuid) != null;
        BukkitTask task = expiryTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        return wasProtected;
    }

    /** Silent cleanup, e.g. on quit - no messaging. */
    public void clear(UUID uuid) {
        forfeit(uuid);
    }

    public void clearAll() {
        protectedUntil.clear();
        for (BukkitTask task : expiryTasks.values()) {
            task.cancel();
        }
        expiryTasks.clear();
    }
}
