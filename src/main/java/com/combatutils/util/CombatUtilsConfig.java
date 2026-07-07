package com.combatutils.util;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads and caches values from config.yml so they aren't re-parsed on every event. */
public final class CombatUtilsConfig {

    private final JavaPlugin plugin;

    private int maxAttackers;
    private long combatWindowMillis;
    private boolean cancelBlockedDamage;
    private double reducedDamageMultiplier;
    private boolean notifyAttacker;
    private boolean notifyVictim;
    private boolean useActionbarForAttacker;
    private Set<String> disabledWorlds;
    private boolean restrictProtectedCounterattack;

    private boolean combatTagEnabled;
    private long combatTagDurationMillis;
    private boolean tagAttacker;
    private boolean tagVictim;
    private boolean punishCombatLog;
    private boolean combatTagNotifyStaff;

    private boolean combatTimerBossBarEnabled;
    private String combatTimerBossBarText;
    private BossBar.Color combatTimerBossBarColor;
    private BossBar.Overlay combatTimerBossBarOverlay;

    private boolean bossBarEnabled;
    private int bossBarDurationSeconds;
    private String bossBarText;
    private BossBar.Color bossBarColor;
    private BossBar.Overlay bossBarOverlay;

    private boolean staffAlertEnabled;
    private int staffAlertThreshold;
    private long staffAlertWindowMillis;
    private String staffAlertPermission;

    private boolean creativeSpectatorCheckEnabled;
    private boolean citizensCheckEnabled;
    private boolean worldGuardCheckEnabled;

    private boolean itemRestrictionsEnabled;

    private boolean cooldownsEnabled;
    private Map<Material, Integer> cooldownSeconds;

    private boolean blockedInCombatEnabled;
    private Set<Material> blockedInCombatItems;

    private boolean limitedPerFightEnabled;
    private Map<Material, Integer> limitedPerFightAmounts;

    private boolean weaponWaitEnabled;
    private Map<Material, Double> weaponWaitSeconds;

    private boolean escapePreventionEnabled;
    private Set<String> blockedCommands;

    private boolean spawnProtectionEnabled;
    private long spawnProtectionMillis;

    private boolean oldPvpEnabled;
    private Set<String> oldPvpWorlds;
    private double oldPvpAttackSpeed;

    private boolean knockbackEnabled;
    private double knockbackMultiplier;

    private boolean cpsCheckEnabled;
    private int cpsThreshold;
    private int cpsSustainedSeconds;
    private long cpsAlertCooldownMillis;

    private boolean killstreaksEnabled;
    private List<Integer> killstreakMilestones;

    private boolean bountyEnabled;
    private double bountyMinAmount;
    private String bountyPayoutCommand;
    private String bountyChargeCommand;

    private boolean statsEnabled;

    public CombatUtilsConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        this.maxAttackers = Math.max(1, cfg.getInt("max-attackers", 3));
        this.combatWindowMillis = Math.max(1, cfg.getInt("combat-window-seconds", 10)) * 1000L;
        this.cancelBlockedDamage = cfg.getBoolean("cancel-blocked-damage", true);
        this.reducedDamageMultiplier = clamp(cfg.getDouble("reduced-damage-multiplier", 0.0), 0.0, 1.0);
        this.notifyAttacker = cfg.getBoolean("notify-attacker", true);
        this.notifyVictim = cfg.getBoolean("notify-victim", true);
        this.useActionbarForAttacker = cfg.getBoolean("use-actionbar-for-attacker", true);
        this.disabledWorlds = new HashSet<>(cfg.getStringList("disabled-worlds"));
        this.restrictProtectedCounterattack = cfg.getBoolean("restrict-protected-counterattack", true);

        this.combatTagEnabled = cfg.getBoolean("combat-tag.enabled", true);
        this.combatTagDurationMillis = Math.max(1, cfg.getInt("combat-tag.duration-seconds", 15)) * 1000L;
        this.tagAttacker = cfg.getBoolean("combat-tag.tag-attacker", true);
        this.tagVictim = cfg.getBoolean("combat-tag.tag-victim", true);
        this.punishCombatLog = cfg.getBoolean("combat-tag.punish-combat-log", true);
        this.combatTagNotifyStaff = cfg.getBoolean("combat-tag.notify-staff", true);

        this.combatTimerBossBarEnabled = cfg.getBoolean("combat-tag.timer-bossbar.enabled", true);
        this.combatTimerBossBarText = cfg.getString("combat-tag.timer-bossbar.text", "&e&lIN COMBAT &7» &e%time%s remaining");
        this.combatTimerBossBarColor = parseEnum(BossBar.Color.class, cfg.getString("combat-tag.timer-bossbar.color", "YELLOW"), BossBar.Color.YELLOW);
        this.combatTimerBossBarOverlay = parseEnum(BossBar.Overlay.class, cfg.getString("combat-tag.timer-bossbar.overlay", "PROGRESS"), BossBar.Overlay.PROGRESS);

        this.bossBarEnabled = cfg.getBoolean("boss-bar.enabled", true);
        this.bossBarDurationSeconds = Math.max(1, cfg.getInt("boss-bar.duration-seconds", 4));
        this.bossBarText = cfg.getString("boss-bar.text", "&c&lProtected! &7(%count%/%max% attackers)");
        this.bossBarColor = parseEnum(BossBar.Color.class, cfg.getString("boss-bar.color", "RED"), BossBar.Color.RED);
        this.bossBarOverlay = parseEnum(BossBar.Overlay.class, cfg.getString("boss-bar.overlay", "PROGRESS"), BossBar.Overlay.PROGRESS);

        this.staffAlertEnabled = cfg.getBoolean("staff-alerts.enabled", true);
        this.staffAlertThreshold = Math.max(1, cfg.getInt("staff-alerts.threshold", 5));
        this.staffAlertWindowMillis = Math.max(1, cfg.getInt("staff-alerts.window-seconds", 15)) * 1000L;
        this.staffAlertPermission = cfg.getString("staff-alerts.permission", "combatutils.notify");

        this.creativeSpectatorCheckEnabled = cfg.getBoolean("environment-checks.creative-or-spectator.enabled", true);
        this.citizensCheckEnabled = cfg.getBoolean("environment-checks.citizens-npc.enabled", true);
        this.worldGuardCheckEnabled = cfg.getBoolean("environment-checks.worldguard.enabled", true);

        this.itemRestrictionsEnabled = cfg.getBoolean("item-restrictions.enabled", true);

        this.cooldownsEnabled = cfg.getBoolean("item-restrictions.cooldowns.enabled", true);
        this.cooldownSeconds = parseMaterialIntMap(cfg.getConfigurationSection("item-restrictions.cooldowns.items"));

        this.blockedInCombatEnabled = cfg.getBoolean("item-restrictions.blocked-in-combat.enabled", true);
        this.blockedInCombatItems = parseMaterialSet(cfg.getStringList("item-restrictions.blocked-in-combat.items"));

        this.limitedPerFightEnabled = cfg.getBoolean("item-restrictions.limited-per-fight.enabled", true);
        this.limitedPerFightAmounts = parseMaterialIntMap(cfg.getConfigurationSection("item-restrictions.limited-per-fight.items"));

        this.weaponWaitEnabled = cfg.getBoolean("item-restrictions.weapon-wait.enabled", true);
        this.weaponWaitSeconds = parseMaterialDoubleMap(cfg.getConfigurationSection("item-restrictions.weapon-wait.weapons"));

        this.escapePreventionEnabled = cfg.getBoolean("escape-prevention.enabled", true);
        this.blockedCommands = new HashSet<>();
        for (String command : cfg.getStringList("escape-prevention.blocked-commands")) {
            this.blockedCommands.add(command.toLowerCase().replaceFirst("^/", ""));
        }

        this.spawnProtectionEnabled = cfg.getBoolean("spawn-protection.enabled", true);
        this.spawnProtectionMillis = Math.max(0, cfg.getInt("spawn-protection.duration-seconds", 10)) * 1000L;

        this.oldPvpEnabled = cfg.getBoolean("old-pvp.enabled", false);
        this.oldPvpWorlds = new HashSet<>(cfg.getStringList("old-pvp.worlds"));
        this.oldPvpAttackSpeed = cfg.getDouble("old-pvp.attack-speed", 1024.0);

        this.knockbackEnabled = cfg.getBoolean("knockback.enabled", false);
        this.knockbackMultiplier = cfg.getDouble("knockback.multiplier", 1.0);

        this.cpsCheckEnabled = cfg.getBoolean("anti-cheat.cps.enabled", true);
        this.cpsThreshold = Math.max(1, cfg.getInt("anti-cheat.cps.threshold", 20));
        this.cpsSustainedSeconds = Math.max(1, cfg.getInt("anti-cheat.cps.sustained-seconds", 3));
        this.cpsAlertCooldownMillis = Math.max(1, cfg.getInt("anti-cheat.cps.alert-cooldown-seconds", 30)) * 1000L;

        this.killstreaksEnabled = cfg.getBoolean("killstreaks.enabled", true);
        this.killstreakMilestones = cfg.getIntegerList("killstreaks.milestones");

        this.bountyEnabled = cfg.getBoolean("bounty.enabled", true);
        this.bountyMinAmount = cfg.getDouble("bounty.min-amount", 1.0);
        this.bountyPayoutCommand = cfg.getString("bounty.payout-command", "");
        this.bountyChargeCommand = cfg.getString("bounty.charge-command", "");

        this.statsEnabled = cfg.getBoolean("combat-stats.enabled", true);
    }

    private Map<Material, Integer> parseMaterialIntMap(ConfigurationSection section) {
        Map<Material, Integer> map = new EnumMap<>(Material.class);
        if (section == null) {
            return map;
        }
        for (String key : section.getKeys(false)) {
            Material material = Material.matchMaterial(key);
            if (material == null) {
                plugin.getLogger().warning("Unknown material in config: " + key);
                continue;
            }
            map.put(material, section.getInt(key));
        }
        return map;
    }

    private Map<Material, Double> parseMaterialDoubleMap(ConfigurationSection section) {
        Map<Material, Double> map = new EnumMap<>(Material.class);
        if (section == null) {
            return map;
        }
        for (String key : section.getKeys(false)) {
            Material material = Material.matchMaterial(key);
            if (material == null) {
                plugin.getLogger().warning("Unknown material in config: " + key);
                continue;
            }
            map.put(material, section.getDouble(key));
        }
        return map;
    }

    private Set<Material> parseMaterialSet(List<String> names) {
        Set<Material> set = EnumSet.noneOf(Material.class);
        for (String name : names) {
            Material material = Material.matchMaterial(name);
            if (material == null) {
                plugin.getLogger().warning("Unknown material in config: " + name);
                continue;
            }
            set.add(material);
        }
        return set;
    }

    private static <T extends Enum<T>> T parseEnum(Class<T> type, String value, T fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public int getMaxAttackers() {
        return maxAttackers;
    }

    public long getCombatWindowMillis() {
        return combatWindowMillis;
    }

    public int getCombatWindowSeconds() {
        return (int) (combatWindowMillis / 1000L);
    }

    public boolean isCancelBlockedDamage() {
        return cancelBlockedDamage;
    }

    public double getReducedDamageMultiplier() {
        return reducedDamageMultiplier;
    }

    public boolean isNotifyAttacker() {
        return notifyAttacker;
    }

    public boolean isNotifyVictim() {
        return notifyVictim;
    }

    public boolean useActionbarForAttacker() {
        return useActionbarForAttacker;
    }

    public boolean isWorldDisabled(String worldName) {
        return disabledWorlds.contains(worldName);
    }

    public List<String> getDisabledWorldsList() {
        return plugin.getConfig().getStringList("disabled-worlds");
    }

    public boolean isRestrictProtectedCounterattack() {
        return restrictProtectedCounterattack;
    }

    public boolean isCombatTagEnabled() {
        return combatTagEnabled;
    }

    public long getCombatTagDurationMillis() {
        return combatTagDurationMillis;
    }

    public boolean isTagAttacker() {
        return tagAttacker;
    }

    public boolean isTagVictim() {
        return tagVictim;
    }

    public boolean isPunishCombatLog() {
        return punishCombatLog;
    }

    public boolean isCombatTagNotifyStaff() {
        return combatTagNotifyStaff;
    }

    public boolean isCombatTimerBossBarEnabled() {
        return combatTimerBossBarEnabled;
    }

    public String getCombatTimerBossBarText() {
        return combatTimerBossBarText;
    }

    public BossBar.Color getCombatTimerBossBarColor() {
        return combatTimerBossBarColor;
    }

    public BossBar.Overlay getCombatTimerBossBarOverlay() {
        return combatTimerBossBarOverlay;
    }

    public boolean isBossBarEnabled() {
        return bossBarEnabled;
    }

    public int getBossBarDurationSeconds() {
        return bossBarDurationSeconds;
    }

    public String getBossBarText() {
        return bossBarText;
    }

    public BossBar.Color getBossBarColor() {
        return bossBarColor;
    }

    public BossBar.Overlay getBossBarOverlay() {
        return bossBarOverlay;
    }

    public boolean isStaffAlertEnabled() {
        return staffAlertEnabled;
    }

    public int getStaffAlertThreshold() {
        return staffAlertThreshold;
    }

    public long getStaffAlertWindowMillis() {
        return staffAlertWindowMillis;
    }

    public String getStaffAlertPermission() {
        return staffAlertPermission;
    }

    public boolean isCreativeSpectatorCheckEnabled() {
        return creativeSpectatorCheckEnabled;
    }

    public boolean isCitizensCheckEnabled() {
        return citizensCheckEnabled;
    }

    public boolean isWorldGuardCheckEnabled() {
        return worldGuardCheckEnabled;
    }

    public boolean isItemRestrictionsEnabled() {
        return itemRestrictionsEnabled;
    }

    public boolean isCooldownsEnabled() {
        return cooldownsEnabled;
    }

    public Integer getCooldownSeconds(Material material) {
        return cooldownSeconds.get(material);
    }

    public boolean isBlockedInCombatEnabled() {
        return blockedInCombatEnabled;
    }

    public boolean isBlockedInCombat(Material material) {
        return blockedInCombatItems.contains(material);
    }

    public boolean isLimitedPerFightEnabled() {
        return limitedPerFightEnabled;
    }

    public Integer getLimitedPerFightAmount(Material material) {
        return limitedPerFightAmounts.get(material);
    }

    public Map<Material, Integer> getLimitedPerFightAmounts() {
        return Collections.unmodifiableMap(limitedPerFightAmounts);
    }

    public boolean isWeaponWaitEnabled() {
        return weaponWaitEnabled;
    }

    public Double getWeaponWaitSeconds(Material material) {
        return weaponWaitSeconds.get(material);
    }

    public boolean isEscapePreventionEnabled() {
        return escapePreventionEnabled;
    }

    public boolean isBlockedCommand(String commandLabel) {
        return blockedCommands.contains(commandLabel.toLowerCase());
    }

    public boolean isSpawnProtectionEnabled() {
        return spawnProtectionEnabled;
    }

    public long getSpawnProtectionMillis() {
        return spawnProtectionMillis;
    }

    public boolean isOldPvpEnabled() {
        return oldPvpEnabled;
    }

    public boolean isOldPvpWorld(String worldName) {
        return oldPvpWorlds.contains(worldName);
    }

    public double getOldPvpAttackSpeed() {
        return oldPvpAttackSpeed;
    }

    public boolean isKnockbackEnabled() {
        return knockbackEnabled;
    }

    public double getKnockbackMultiplier() {
        return knockbackMultiplier;
    }

    public boolean isCpsCheckEnabled() {
        return cpsCheckEnabled;
    }

    public int getCpsThreshold() {
        return cpsThreshold;
    }

    public int getCpsSustainedSeconds() {
        return cpsSustainedSeconds;
    }

    public long getCpsAlertCooldownMillis() {
        return cpsAlertCooldownMillis;
    }

    public boolean isKillstreaksEnabled() {
        return killstreaksEnabled;
    }

    public List<Integer> getKillstreakMilestones() {
        return killstreakMilestones;
    }

    public boolean isBountyEnabled() {
        return bountyEnabled;
    }

    public double getBountyMinAmount() {
        return bountyMinAmount;
    }

    public String getBountyPayoutCommand() {
        return bountyPayoutCommand;
    }

    public String getBountyChargeCommand() {
        return bountyChargeCommand;
    }

    public boolean isStatsEnabled() {
        return statsEnabled;
    }

    /** Generic formatter for ad-hoc placeholder pairs not covered by the other overloads. */
    public Component formatCustom(String key, String... placeholders) {
        return format(key, placeholders);
    }

    private Component format(String key, String... placeholders) {
        String raw = plugin.getConfig().getString("messages." + key, "");
        raw = raw.replace("%max%", String.valueOf(maxAttackers))
                .replace("%window%", String.valueOf(getCombatWindowSeconds()));
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            raw = raw.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        return LegacyComponentSerializer.legacyAmpersand().deserialize(raw);
    }

    /** Builds a Component from a message key, substituting placeholders and legacy '&' colour codes. */
    public Component formatMessage(String key, Player victim, Player attacker) {
        return format(key,
                "victim", victim != null ? victim.getName() : "",
                "attacker", attacker != null ? attacker.getName() : "");
    }

    public Component formatMessage(String key, String victimName, String attackerName) {
        return format(key, "victim", victimName, "attacker", attackerName);
    }

    public Component formatItemMessage(String key, String itemName, String time) {
        return format(key, "item", itemName, "time", time);
    }

    public Component formatRaw(String key) {
        return format(key);
    }
}
