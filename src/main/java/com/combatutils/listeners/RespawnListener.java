package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatUtilsConfig;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

/** Grants temporary spawn-protection damage immunity after respawn, with chat feedback on start/end. */
public final class RespawnListener implements Listener {

    private final CombatUtils plugin;

    public RespawnListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        if (!cfg.isSpawnProtectionEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        long durationMillis = cfg.getSpawnProtectionMillis();

        plugin.getSpawnProtectionManager().protect(player, durationMillis, () -> {
            Player online = Bukkit.getPlayer(player.getUniqueId());
            if (online != null) {
                online.sendMessage(cfg.formatRaw("spawn-protection-ended"));
            }
        });

        player.sendMessage(cfg.formatCustom("spawn-protection-granted",
                "time", String.valueOf(durationMillis / 1000L)));
    }
}
