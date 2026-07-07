package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;

/** Records left-click (arm swing) timestamps for the CPS/autoclicker check. */
public final class AntiCheatListener implements Listener {

    private final CombatUtils plugin;

    public AntiCheatListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) {
            return;
        }
        if (!plugin.getCombatUtilsConfig().isCpsCheckEnabled()) {
            return;
        }
        plugin.getCpsTracker().recordSwing(event.getPlayer().getUniqueId());
    }
}
