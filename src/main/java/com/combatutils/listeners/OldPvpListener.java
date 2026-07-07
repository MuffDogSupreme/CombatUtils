package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/** Applies/removes the old-PvP attack-speed override as players join or change worlds. */
public final class OldPvpListener implements Listener {

    private final CombatUtils plugin;

    public OldPvpListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getOldPvpManager().applyFor(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.getOldPvpManager().applyFor(event.getPlayer());
    }
}
