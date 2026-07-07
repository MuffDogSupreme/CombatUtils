package com.combatutils.commands;

import com.combatutils.CombatUtils;
import com.combatutils.util.CombatTracker;
import com.combatutils.util.CombatUtilsConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class CombatUtilsCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "status", "simulate", "bounty", "top");
    private static final List<String> BOUNTY_SUBCOMMANDS = List.of("set", "list", "clear");

    private final CombatUtils plugin;

    public CombatUtilsCommand(CombatUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (args.length == 0) {
            if (!require(sender, "combatutils.admin")) {
                return true;
            }
            sendStatus(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                if (!require(sender, "combatutils.admin")) {
                    return true;
                }
                try {
                    plugin.getCombatUtilsConfig().reload();
                    sender.sendMessage(plugin.getCombatUtilsConfig().formatRaw("reload-success"));
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to reload config.yml: " + e.getMessage());
                    sender.sendMessage(Component.text("Failed to reload config.yml: " + e.getMessage(), NamedTextColor.RED));
                }
            }
            case "status" -> {
                if (!require(sender, "combatutils.admin")) {
                    return true;
                }
                if (args.length >= 2) {
                    sendPlayerStatus(sender, args[1]);
                } else {
                    sendStatus(sender);
                }
            }
            case "simulate" -> {
                if (!require(sender, "combatutils.admin")) {
                    return true;
                }
                simulate(sender, args);
            }
            case "bounty" -> bounty(sender, args);
            case "top" -> {
                if (!require(sender, "combatutils.stats")) {
                    return true;
                }
                top(sender);
            }
            default -> {
                if (!require(sender, "combatutils.admin")) {
                    return true;
                }
                sendStatus(sender);
            }
        }
        return true;
    }

    private boolean require(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sender.sendMessage(plugin.getCombatUtilsConfig().formatRaw("no-permission"));
        return false;
    }

    private void sendStatus(CommandSender sender) {
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        sender.sendMessage(cfg.formatRaw("status-header"));
        sender.sendMessage(Component.text("  max-attackers: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.getMaxAttackers(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  combat-window-seconds: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.getCombatWindowSeconds(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  cancel-blocked-damage: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.isCancelBlockedDamage(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  disabled-worlds: ", NamedTextColor.GRAY)
                .append(Component.text(String.join(", ", cfg.getDisabledWorldsList()), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  item-restrictions enabled: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.isItemRestrictionsEnabled(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  old-pvp enabled: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.isOldPvpEnabled(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  knockback multiplier: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.isKnockbackEnabled() ? cfg.getKnockbackMultiplier() : 1.0, NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("  spawn-protection: ", NamedTextColor.GRAY)
                .append(Component.text(cfg.isSpawnProtectionEnabled()
                        ? (cfg.getSpawnProtectionMillis() / 1000L) + "s" : "disabled", NamedTextColor.WHITE)));
    }

    private void sendPlayerStatus(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayerExact(playerName);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found or offline: " + playerName, NamedTextColor.RED));
            return;
        }
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        int active = plugin.getCombatTracker().activeAttackerCount(target.getUniqueId(), cfg.getCombatWindowMillis());
        sender.sendMessage(Component.text(target.getName() + " currently has ", NamedTextColor.GRAY)
                .append(Component.text(active, NamedTextColor.WHITE))
                .append(Component.text(" / " + cfg.getMaxAttackers() + " active attacker slots used.", NamedTextColor.GRAY)));
    }

    /**
     * Debug helper: simulates {@code max-attackers} distinct fake attackers filling a victim's
     * engagement slots, then a further batch of blocked hits from one more fake attacker - so the
     * blocking / boss bar / staff-alert pipeline can be verified without needing real 2nd/3rd accounts.
     */
    private void simulate(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /combatutils simulate <victim> [extraBlockedHits]", NamedTextColor.RED));
            return;
        }
        Player victim = Bukkit.getPlayerExact(args[1]);
        if (victim == null) {
            sender.sendMessage(Component.text("Player not found or offline: " + args[1], NamedTextColor.RED));
            return;
        }

        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        int extraBlockedHits = cfg.getStaffAlertThreshold();
        if (args.length >= 3) {
            try {
                extraBlockedHits = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException ignored) {
                // fall back to default
            }
        }

        CombatTracker tracker = plugin.getCombatTracker();
        int max = cfg.getMaxAttackers();
        long window = cfg.getCombatWindowMillis();
        UUID victimId = victim.getUniqueId();

        int filled = 0;
        for (int i = 0; i < max; i++) {
            if (tracker.registerHit(victimId, UUID.randomUUID(), max, window)) {
                filled++;
            }
        }

        UUID blockedAttacker = UUID.randomUUID();
        int blockedCount = 0;
        for (int i = 0; i < extraBlockedHits; i++) {
            boolean allowed = tracker.registerHit(victimId, blockedAttacker, max, window);
            if (allowed) {
                continue;
            }
            blockedCount++;

            if (cfg.isBossBarEnabled()) {
                int activeCount = tracker.activeAttackerCount(victimId, window);
                plugin.getBossBarManager().showProtection(
                        victim, activeCount, max, cfg.getBossBarDurationSeconds(),
                        cfg.getBossBarText(), cfg.getBossBarColor(), cfg.getBossBarOverlay()
                );
            }
            if (cfg.isNotifyVictim()) {
                victim.sendMessage(cfg.formatMessage("victim-protected", victim.getName(), "SimulatedAttacker"));
            }
            if (cfg.isStaffAlertEnabled()) {
                boolean triggered = plugin.getStaffAlertTracker().recordAndCheckThreshold(
                        blockedAttacker, victimId, cfg.getStaffAlertThreshold(), cfg.getStaffAlertWindowMillis());
                if (triggered) {
                    Component alert = cfg.formatMessage("staff-alert-spam", victim.getName(), "SimulatedAttacker");
                    for (Player staff : Bukkit.getOnlinePlayers()) {
                        if (staff.hasPermission(cfg.getStaffAlertPermission())) {
                            staff.sendMessage(alert);
                        }
                    }
                }
            }
        }

        sender.sendMessage(Component.text(
                "Simulated " + filled + " filler attacker(s) filling the slots, then " + extraBlockedHits
                        + " extra hit(s) on " + victim.getName() + " -> " + blockedCount + " were blocked.",
                NamedTextColor.YELLOW));
    }

    private void bounty(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /combatutils bounty <set|list|clear>", NamedTextColor.RED));
            return;
        }
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        if (!cfg.isBountyEnabled()) {
            sender.sendMessage(Component.text("The bounty system is disabled.", NamedTextColor.RED));
            return;
        }

        switch (args[1].toLowerCase()) {
            case "set" -> {
                if (!require(sender, "combatutils.bounty")) {
                    return;
                }
                if (args.length < 4) {
                    sender.sendMessage(Component.text("Usage: /combatutils bounty set <player> <amount>", NamedTextColor.RED));
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                double amount;
                try {
                    amount = Double.parseDouble(args[3]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text("Invalid amount: " + args[3], NamedTextColor.RED));
                    return;
                }
                if (amount < cfg.getBountyMinAmount()) {
                    sender.sendMessage(Component.text("Minimum bounty amount is " + cfg.getBountyMinAmount(), NamedTextColor.RED));
                    return;
                }

                String chargeCommand = cfg.getBountyChargeCommand();
                if (chargeCommand != null && !chargeCommand.isBlank()) {
                    String dispatched = chargeCommand.replace("%player%", sender.getName())
                            .replace("%amount%", String.valueOf(amount));
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), dispatched);
                }

                double newTotal = plugin.getBountyStore().addBounty(target.getUniqueId(), target.getName(), amount);
                Component announcement = cfg.formatCustom("bounty-set",
                        "player", sender.getName(), "victim", target.getName() != null ? target.getName() : args[2],
                        "amount", String.valueOf(amount), "total", String.valueOf(newTotal));
                Bukkit.broadcast(announcement);
            }
            case "list" -> {
                if (!require(sender, "combatutils.bounty")) {
                    return;
                }
                var bounties = plugin.getBountyStore().getAllBounties();
                if (bounties.isEmpty()) {
                    sender.sendMessage(Component.text("There are no active bounties.", NamedTextColor.GRAY));
                    return;
                }
                sender.sendMessage(Component.text("Active bounties:", NamedTextColor.YELLOW));
                bounties.entrySet().stream()
                        .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                        .forEach(entry -> sender.sendMessage(Component.text(
                                "  " + plugin.getBountyStore().getName(entry.getKey()) + ": " + entry.getValue(),
                                NamedTextColor.GRAY)));
            }
            case "clear" -> {
                if (!require(sender, "combatutils.admin")) {
                    return;
                }
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /combatutils bounty clear <player>", NamedTextColor.RED));
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                double removed = plugin.getBountyStore().clearBounty(target.getUniqueId());
                sender.sendMessage(Component.text("Cleared a bounty of " + removed + " on " + args[2], NamedTextColor.YELLOW));
            }
            default -> sender.sendMessage(Component.text("Usage: /combatutils bounty <set|list|clear>", NamedTextColor.RED));
        }
    }

    private void top(CommandSender sender) {
        var stats = plugin.getCombatStatsStore();
        List<UUID> topKills = stats.topByKills(10);
        if (topKills.isEmpty()) {
            sender.sendMessage(Component.text("No combat stats recorded yet.", NamedTextColor.GRAY));
            return;
        }
        sender.sendMessage(Component.text("Top kills:", NamedTextColor.YELLOW));
        int rank = 1;
        for (UUID uuid : topKills) {
            sender.sendMessage(Component.text(
                    "  #" + rank + " " + stats.getName(uuid) + " - " + stats.getKills(uuid) + " kills, "
                            + stats.getDeaths(uuid) + " deaths, " + String.format("%.2f", stats.getKdr(uuid)) + " KDR",
                    NamedTextColor.GRAY));
            rank++;
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("status") || args[0].equalsIgnoreCase("simulate"))) {
            String partial = args[1].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(partial))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("bounty")) {
            return BOUNTY_SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("bounty")
                && (args[1].equalsIgnoreCase("set") || args[1].equalsIgnoreCase("clear"))) {
            String partial = args[2].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(partial))
                    .collect(Collectors.toList());
        }
        return Stream.<String>empty().collect(Collectors.toList());
    }
}
