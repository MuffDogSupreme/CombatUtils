package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatUtilsConfig;
import com.combatutils.util.Format;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Enforces item cooldowns, items blocked entirely while combat-tagged, and per-fight use limits. */
public final class ItemRestrictionListener implements Listener {

    private final CombatUtils plugin;

    public ItemRestrictionListener(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getItem() == null) {
            return;
        }
        handleItemUse(event.getPlayer(), event.getItem().getType(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        handleItemUse(event.getPlayer(), event.getItem().getType(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        handleItemUse(player, Material.TOTEM_OF_UNDYING, event);
    }

    private void handleItemUse(Player player, Material material, Cancellable event) {
        if (player.hasPermission("combatutils.bypass.items")) {
            return;
        }
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        if (!cfg.isItemRestrictionsEnabled()) {
            return;
        }

        if (cfg.isBlockedInCombatEnabled() && cfg.isBlockedInCombat(material)
                && plugin.getCombatTagManager().isTagged(player.getUniqueId())) {
            event.setCancelled(true);
            notify(player, cfg, "item-blocked-combat", Format.niceName(material), "0");
            return;
        }

        if (cfg.isCooldownsEnabled()) {
            Integer cooldownSeconds = cfg.getCooldownSeconds(material);
            if (cooldownSeconds != null && cooldownSeconds > 0) {
                long remaining = plugin.getItemCooldownManager().getRemainingSeconds(player.getUniqueId(), material, cooldownSeconds);
                if (remaining > 0) {
                    event.setCancelled(true);
                    notify(player, cfg, "item-cooldown", Format.niceName(material), String.valueOf(remaining));
                    return;
                }
                plugin.getItemCooldownManager().recordUse(player.getUniqueId(), material);
            }
        }

        if (cfg.isLimitedPerFightEnabled()) {
            Integer limit = cfg.getLimitedPerFightAmount(material);
            if (limit != null && limit > 0) {
                if (plugin.getItemUsageLimiter().wouldExceedLimit(player.getUniqueId(), material, limit)) {
                    event.setCancelled(true);
                    notify(player, cfg, "item-limit-reached", Format.niceName(material), "0");
                    return;
                }
                plugin.getItemUsageLimiter().recordUse(player.getUniqueId(), material);
            }
        }
    }

    private void notify(Player player, CombatUtilsConfig cfg, String key, String item, String time) {
        Component message = cfg.formatItemMessage(key, item, time);
        player.sendActionBar(message);
        player.sendMessage(message);
    }
}
