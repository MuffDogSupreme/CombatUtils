package com.combatutils.listeners;

import com.combatutils.CombatUtils;
import com.combatutils.integration.WorldGuardHook;
import com.combatutils.util.CombatTracker;
import com.combatutils.util.CombatUtilsConfig;
import com.combatutils.util.Format;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.ProjectileSource;

import java.util.Map;

public final class DamageListener implements Listener {

    private final CombatUtils plugin;
    private final CombatTracker tracker;

    public DamageListener(CombatUtils plugin) {
        this.plugin = plugin;
        this.tracker = plugin.getCombatTracker();
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }

        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();

        if (cfg.isWorldDisabled(victim.getWorld().getName())) {
            return;
        }

        boolean checksBypassed = attacker.hasPermission("combatutils.bypass.checks")
                || victim.hasPermission("combatutils.bypass.checks");
        if (!checksBypassed && isEnvironmentBlocked(victim, attacker, cfg)) {
            return;
        }

        if (cfg.isSpawnProtectionEnabled()) {
            if (!checksBypassed && plugin.getSpawnProtectionManager().isProtected(victim.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
            // Choosing to attack someone forfeits the attacker's own spawn protection.
            if (plugin.getSpawnProtectionManager().forfeit(attacker.getUniqueId())) {
                attacker.sendMessage(cfg.formatRaw("spawn-protection-forfeited"));
            }
        }

        if (!attacker.hasPermission("combatutils.bypass.limit") && cfg.isRestrictProtectedCounterattack()) {
            int attackerActiveAttackers = tracker.activeAttackerCount(attacker.getUniqueId(), cfg.getCombatWindowMillis());
            boolean attackerIsAtCap = attackerActiveAttackers >= cfg.getMaxAttackers();
            boolean victimIsOneOfAttackersAttackers = tracker.isEngagedAttacker(
                    attacker.getUniqueId(), victim.getUniqueId(), cfg.getCombatWindowMillis());
            if (attackerIsAtCap && !victimIsOneOfAttackersAttackers) {
                event.setCancelled(true);
                Component message = cfg.formatMessage("protected-cannot-counter", victim, attacker);
                if (cfg.useActionbarForAttacker()) {
                    attacker.sendActionBar(message);
                } else {
                    attacker.sendMessage(message);
                }
                return;
            }
        }

        if (!attacker.hasPermission("combatutils.bypass.items")
                && cfg.isItemRestrictionsEnabled() && cfg.isWeaponWaitEnabled()
                && applyWeaponWindup(event, attacker, cfg)) {
            return;
        }

        if (attacker.hasPermission("combatutils.bypass.limit") || victim.hasPermission("combatutils.exempt")) {
            return;
        }

        boolean allowed = tracker.registerHit(
                victim.getUniqueId(),
                attacker.getUniqueId(),
                cfg.getMaxAttackers(),
                cfg.getCombatWindowMillis()
        );

        if (allowed) {
            if (cfg.isCombatTagEnabled()) {
                if (cfg.isTagVictim()) {
                    announceCombatStart(victim, cfg);
                }
                if (cfg.isTagAttacker()) {
                    announceCombatStart(attacker, cfg);
                }
            }
            return;
        }

        if (cfg.isCancelBlockedDamage()) {
            event.setCancelled(true);
        } else {
            event.setDamage(event.getDamage() * cfg.getReducedDamageMultiplier());
        }

        if (cfg.isNotifyAttacker()) {
            Component message = cfg.formatMessage("attacker-blocked", victim, attacker);
            if (cfg.useActionbarForAttacker()) {
                attacker.sendActionBar(message);
            } else {
                attacker.sendMessage(message);
            }
        }

        if (cfg.isNotifyVictim()) {
            victim.sendMessage(cfg.formatMessage("victim-protected", victim, attacker));
        }

        if (cfg.isBossBarEnabled()) {
            int activeCount = tracker.activeAttackerCount(victim.getUniqueId(), cfg.getCombatWindowMillis());
            plugin.getBossBarManager().showProtection(
                    victim, activeCount, cfg.getMaxAttackers(), cfg.getBossBarDurationSeconds(),
                    cfg.getBossBarText(), cfg.getBossBarColor(), cfg.getBossBarOverlay()
            );
        }

        if (cfg.isStaffAlertEnabled()) {
            boolean triggered = plugin.getStaffAlertTracker().recordAndCheckThreshold(
                    attacker.getUniqueId(), victim.getUniqueId(), cfg.getStaffAlertThreshold(), cfg.getStaffAlertWindowMillis()
            );
            if (triggered) {
                Component alert = cfg.formatMessage("staff-alert-spam", victim, attacker);
                for (Player staff : Bukkit.getOnlinePlayers()) {
                    if (staff.hasPermission(cfg.getStaffAlertPermission())) {
                        staff.sendMessage(alert);
                    }
                }
            }
        }
    }

    /** Tags the player, (re)starts their combat-timer boss bar, and - only on a fresh tag - sends chat feedback. */
    private void announceCombatStart(Player player, CombatUtilsConfig cfg) {
        boolean wasAlreadyTagged = plugin.getCombatTagManager().isTagged(player.getUniqueId());
        long duration = cfg.getCombatTagDurationMillis();
        plugin.getCombatTagManager().tag(player.getUniqueId(), duration);

        if (cfg.isCombatTimerBossBarEnabled()) {
            plugin.getCombatTimerBossBarManager().start(player, duration, cfg.getCombatTimerBossBarText(),
                    cfg.getCombatTimerBossBarColor(), cfg.getCombatTimerBossBarOverlay(),
                    () -> player.sendMessage(cfg.formatRaw("combat-ended")));
        }

        if (!wasAlreadyTagged) {
            player.sendMessage(cfg.formatCustom("combat-started", "time", String.valueOf(duration / 1000L)));
            warnOverLimitItems(player, cfg);
        }
    }

    /** Tells a player up-front which restricted items they're carrying more of than the per-fight limit allows. */
    private void warnOverLimitItems(Player player, CombatUtilsConfig cfg) {
        if (!cfg.isItemRestrictionsEnabled() || !cfg.isLimitedPerFightEnabled()) {
            return;
        }
        for (Map.Entry<Material, Integer> entry : cfg.getLimitedPerFightAmounts().entrySet()) {
            Material material = entry.getKey();
            int limit = entry.getValue();
            int count = countMaterial(player, material);
            if (count > limit) {
                player.sendMessage(cfg.formatCustom("fight-start-item-warning",
                        "item", Format.niceName(material), "count", String.valueOf(count), "limit", String.valueOf(limit)));
            }
        }
    }

    private int countMaterial(Player player, Material material) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == material) {
                count += stack.getAmount();
            }
        }
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand.getType() == material) {
            count += offHand.getAmount();
        }
        return count;
    }

    /** Returns true (and cancels the event) if the attacker's weapon is still winding up from its last use. */
    private boolean applyWeaponWindup(EntityDamageByEntityEvent event, Player attacker, CombatUtilsConfig cfg) {
        Material weapon = resolveWeaponMaterial(event.getDamager(), attacker);
        if (weapon == null) {
            return false;
        }
        Double waitSeconds = cfg.getWeaponWaitSeconds(weapon);
        if (waitSeconds == null || waitSeconds <= 0) {
            return false;
        }

        double remaining = plugin.getWeaponWindupManager().getRemainingSeconds(attacker.getUniqueId(), weapon, waitSeconds);
        if (remaining > 0) {
            event.setCancelled(true);
            attacker.sendActionBar(cfg.formatItemMessage("weapon-wait", weapon.name(), String.format("%.1f", remaining)));
            return true;
        }

        plugin.getWeaponWindupManager().recordUse(attacker.getUniqueId(), weapon);
        return false;
    }

    private Material resolveWeaponMaterial(Entity damager, Player attacker) {
        if (damager instanceof Trident) {
            return Material.TRIDENT;
        }
        if (damager instanceof Player) {
            return attacker.getInventory().getItemInMainHand().getType();
        }
        return null;
    }

    private boolean isEnvironmentBlocked(Player victim, Player attacker, CombatUtilsConfig cfg) {
        if (cfg.isCreativeSpectatorCheckEnabled()) {
            GameMode victimMode = victim.getGameMode();
            GameMode attackerMode = attacker.getGameMode();
            if (victimMode == GameMode.CREATIVE || victimMode == GameMode.SPECTATOR
                    || attackerMode == GameMode.CREATIVE || attackerMode == GameMode.SPECTATOR) {
                return true;
            }
        }

        if (cfg.isCitizensCheckEnabled() && (victim.hasMetadata("NPC") || attacker.hasMetadata("NPC"))) {
            return true;
        }

        if (cfg.isWorldGuardCheckEnabled()) {
            WorldGuardHook hook = plugin.getWorldGuardHook();
            if (hook != null && !hook.isPvpAllowed(victim.getLocation())) {
                return true;
            }
        }

        return false;
    }

    /** Resolves the actual player responsible for a damage source (direct hit or projectile/potion shooter). */
    private Player resolveAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Player player) {
                return player;
            }
        }
        return null;
    }
}
