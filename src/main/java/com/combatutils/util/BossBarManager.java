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

/** Shows a temporary "protected" boss bar on a victim while CombatUtils is actively blocking extra attackers. */
public final class BossBarManager {

    private final JavaPlugin plugin;
    private final Map<UUID, BossBar> activeBars = new HashMap<>();
    private final Map<UUID, BukkitTask> hideTasks = new HashMap<>();

    public BossBarManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void showProtection(Player victim, int activeCount, int max, int durationSeconds,
                                String textTemplate, BossBar.Color color, BossBar.Overlay overlay) {
        UUID id = victim.getUniqueId();

        BukkitTask existing = hideTasks.remove(id);
        if (existing != null) {
            existing.cancel();
        }

        String raw = textTemplate
                .replace("%count%", String.valueOf(activeCount))
                .replace("%max%", String.valueOf(max));
        Component title = LegacyComponentSerializer.legacyAmpersand().deserialize(raw);
        float progress = (float) Math.min(1.0, Math.max(0.0, (double) activeCount / max));

        BossBar bar = activeBars.get(id);
        if (bar == null) {
            bar = BossBar.bossBar(title, progress, color, overlay);
            activeBars.put(id, bar);
            victim.showBossBar(bar);
        } else {
            bar.name(title);
            bar.progress(progress);
            bar.color(color);
            bar.overlay(overlay);
        }

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> hide(id), durationSeconds * 20L);
        hideTasks.put(id, task);
    }

    public void hide(UUID id) {
        BossBar bar = activeBars.remove(id);
        if (bar != null) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.hideBossBar(bar);
            }
        }
        BukkitTask task = hideTasks.remove(id);
        if (task != null) {
            task.cancel();
        }
    }

    public void hideAll() {
        for (UUID id : new HashSet<>(activeBars.keySet())) {
            hide(id);
        }
    }
}
