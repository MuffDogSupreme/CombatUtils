package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatUtilsConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerConnectionListener implements Listener {

    private final CombatUtils plugin;

    public PlayerConnectionListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        plugin.getCombatTracker().clearPlayer(player.getUniqueId());
        plugin.getBossBarManager().hide(player.getUniqueId());
        plugin.getItemCooldownManager().clearPlayer(player.getUniqueId());
        plugin.getItemUsageLimiter().clearPlayer(player.getUniqueId());
        plugin.getWeaponWindupManager().clearPlayer(player.getUniqueId());
        plugin.getSpawnProtectionManager().clear(player.getUniqueId());
        plugin.getCpsTracker().clearPlayer(player.getUniqueId());
        plugin.getCombatTimerBossBarManager().stop(player.getUniqueId());

        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        if (cfg.isCombatTagEnabled() && cfg.isPunishCombatLog()
                && plugin.getCombatTagManager().isTagged(player.getUniqueId())) {

            plugin.getCombatLogStore().markPending(player.getUniqueId(), player.getName());

            if (cfg.isCombatTagNotifyStaff()) {
                Component alert = cfg.formatMessage("combat-log-punished", player, player);
                for (Player staff : Bukkit.getOnlinePlayers()) {
                    if (staff.hasPermission(cfg.getStaffAlertPermission())) {
                        staff.sendMessage(alert);
                    }
                }
            }
        }

        plugin.getCombatTagManager().clear(player.getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getCombatLogStore().isPending(player.getUniqueId())) {
            return;
        }
        plugin.getCombatLogStore().clearPending(player.getUniqueId());

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            player.setHealth(0.0);
            player.sendMessage(plugin.getCombatUtilsConfig().formatMessage("combat-log-rejoin-punished", player, player));
            Bukkit.broadcast(plugin.getCombatUtilsConfig().formatCustom("combat-log-death-broadcast", "player", player.getName()));
        }, 5L);
    }
}
