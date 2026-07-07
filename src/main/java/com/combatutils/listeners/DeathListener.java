package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatUtilsConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/** Handles death-time bookkeeping: killstreaks, bounty payouts, and combat stats. */
public final class DeathListener implements Listener {

    private final CombatUtils plugin;

    public DeathListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();

        plugin.getCombatTracker().clearPlayer(victim.getUniqueId());
        plugin.getCombatTagManager().clear(victim.getUniqueId());
        plugin.getCombatTimerBossBarManager().stop(victim.getUniqueId());

        if (cfg.isStatsEnabled()) {
            plugin.getCombatStatsStore().recordDeath(victim.getUniqueId(), victim.getName());
            if (killer != null) {
                plugin.getCombatStatsStore().recordKill(killer.getUniqueId(), killer.getName());
            }
        }

        if (cfg.isKillstreaksEnabled()) {
            int lostStreak = plugin.getKillstreakManager().getStreak(victim.getUniqueId());
            plugin.getKillstreakManager().resetStreak(victim.getUniqueId());
            if (lostStreak > 0) {
                victim.sendMessage(cfg.formatCustom("victim-streak-lost", "streak", String.valueOf(lostStreak)));
            }

            if (killer != null) {
                int streak = plugin.getKillstreakManager().incrementStreak(killer.getUniqueId());
                killer.sendMessage(cfg.formatCustom("kill-feedback",
                        "victim", victim.getName(), "streak", String.valueOf(streak)));
                if (cfg.getKillstreakMilestones().contains(streak)) {
                    Component announcement = cfg.formatCustom("killstreak-announcement",
                            "player", killer.getName(), "streak", String.valueOf(streak));
                    Bukkit.broadcast(announcement);
                }
            }
        }

        if (cfg.isBountyEnabled() && killer != null) {
            double bounty = plugin.getBountyStore().getBounty(victim.getUniqueId());
            if (bounty > 0) {
                plugin.getBountyStore().clearBounty(victim.getUniqueId());

                String payoutCommand = cfg.getBountyPayoutCommand();
                if (payoutCommand != null && !payoutCommand.isBlank()) {
                    String dispatched = payoutCommand.replace("%player%", killer.getName())
                            .replace("%amount%", String.valueOf(bounty));
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), dispatched);
                }

                Component claimed = cfg.formatCustom("bounty-claimed",
                        "player", killer.getName(), "victim", victim.getName(), "amount", String.valueOf(bounty));
                Bukkit.broadcast(claimed);
            }
        }
    }
}
