package com.combatutils.util;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/**
 * A live countdown boss bar shown to a player for as long as they're combat-tagged.
 * Restarting it (e.g. on a fresh hit) extends the timer back to the full duration.
 */
public final class CombatTimerBossBarManager {

    private final JavaPlugin plugin;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();
    private final Map<UUID, Long> endTimes = new HashMap<>();

    public CombatTimerBossBarManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start(Player player, long durationMillis, String textTemplate, BossBar.Color color, BossBar.Overlay overlay, Runnable onNaturalExpiry) {
        UUID id = player.getUniqueId();
        endTimes.put(id, System.currentTimeMillis() + durationMillis);

        BossBar bar = bars.get(id);
        if (bar == null) {
            bar = BossBar.bossBar(Component.text("Combat"), 1f, color, overlay);
            bars.put(id, bar);
            player.showBossBar(bar);
        } else {
            bar.color(color);
            bar.overlay(overlay);
        }
        updateBar(id, textTemplate, durationMillis);

        BukkitTask existing = tasks.remove(id);
        if (existing != null) {
            existing.cancel();
        }
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(id, textTemplate, durationMillis, onNaturalExpiry), 20L, 20L);
        tasks.put(id, task);
    }

    private void tick(UUID id, String textTemplate, long totalDurationMillis, Runnable onNaturalExpiry) {
        Long endTime = endTimes.get(id);
        if (endTime == null) {
            stop(id);
            return;
        }
        long remaining = endTime - System.currentTimeMillis();
        if (remaining <= 0) {
            stop(id);
            if (onNaturalExpiry != null) {
                onNaturalExpiry.run();
            }
            return;
        }
        updateBar(id, textTemplate, remaining);
    }

    private void updateBar(UUID id, String textTemplate, long remainingMillis) {
        BossBar bar = bars.get(id);
        if (bar == null) {
            return;
        }
        long remainingSeconds = Math.max(0, (remainingMillis + 999) / 1000);
        String raw = textTemplate.replace("%time%", String.valueOf(remainingSeconds));
        bar.name(LegacyComponentSerializer.legacyAmpersand().deserialize(raw));
    }

    /** Stops and hides the bar without sending any message - callers handle their own messaging. */
    public void stop(UUID id) {
        BossBar bar = bars.remove(id);
        if (bar != null) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.hideBossBar(bar);
            }
        }
        BukkitTask task = tasks.remove(id);
        if (task != null) {
            task.cancel();
        }
        endTimes.remove(id);
    }

    public void stopAll() {
        for (UUID id : new HashSet<>(bars.keySet())) {
            stop(id);
        }
    }
}
