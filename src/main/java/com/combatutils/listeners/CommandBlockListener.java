package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatUtilsConfig;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

/** Blocks configured escape commands (e.g. /home, /tpa, /warp) while a player is combat-tagged. */
public final class CommandBlockListener implements Listener {

    private final CombatUtils plugin;

    public CommandBlockListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        if (!cfg.isEscapePreventionEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        if (player.hasPermission("combatutils.bypass.commands")) {
            return;
        }
        if (!plugin.getCombatTagManager().isTagged(player.getUniqueId())) {
            return;
        }

        String label = event.getMessage().substring(1).split(" ")[0].toLowerCase();
        int colon = label.indexOf(':');
        if (colon >= 0) {
            label = label.substring(colon + 1);
        }

        if (cfg.isBlockedCommand(label)) {
            event.setCancelled(true);
            player.sendActionBar(cfg.formatCustom("blocked-command", "command", label));
        }
    }
}
