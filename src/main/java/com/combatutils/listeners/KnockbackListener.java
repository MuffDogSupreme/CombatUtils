package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatUtilsConfig;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityKnockbackByEntityEvent;
import org.bukkit.util.Vector;

/** Scales knockback for player-vs-player hits by a configurable multiplier. */
public final class KnockbackListener implements Listener {

    private final CombatUtils plugin;

    public KnockbackListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onKnockback(EntityKnockbackByEntityEvent event) {
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        if (!cfg.isKnockbackEnabled()) {
            return;
        }
        if (!(event.getEntity() instanceof Player) || !(event.getSourceEntity() instanceof Player)) {
            return;
        }

        Vector scaled = event.getFinalKnockback().clone().multiply(cfg.getKnockbackMultiplier());
        event.setFinalKnockback(scaled);
    }
}
