package com.combatutils;

import com.combatutils.commands.CombatUtilsCommand;
import com.combatutils.integration.WorldGuardHook;
import com.combatutils.listeners.AntiCheatListener;
import com.combatutils.listeners.CommandBlockListener;
import com.combatutils.listeners.DamageListener;
import com.combatutils.listeners.DeathListener;
import com.combatutils.listeners.ItemRestrictionListener;
import com.combatutils.listeners.KnockbackListener;
import com.combatutils.listeners.OldPvpListener;
import com.combatutils.listeners.PlayerConnectionListener;
import com.combatutils.listeners.RespawnListener;
import com.combatutils.util.BossBarManager;
import com.combatutils.util.BountyStore;
import com.combatutils.util.CombatLogStore;
import com.combatutils.util.CombatStatsStore;
import com.combatutils.util.CombatTagManager;
import com.combatutils.util.CombatTimerBossBarManager;
import com.combatutils.util.CombatTracker;
import com.combatutils.util.CombatUtilsConfig;
import com.combatutils.util.CpsTracker;
import com.combatutils.util.ItemCooldownManager;
import com.combatutils.util.ItemUsageLimiter;
import com.combatutils.util.KillstreakManager;
import com.combatutils.util.OldPvpManager;
import com.combatutils.util.SpawnProtectionManager;
import com.combatutils.util.StaffAlertTracker;
import com.combatutils.util.WeaponWindupManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class CombatUtils extends JavaPlugin {

    private CombatUtilsConfig combatUtilsConfig;
    private CombatTracker combatTracker;
    private CombatTagManager combatTagManager;
    private CombatLogStore combatLogStore;
    private BossBarManager bossBarManager;
    private StaffAlertTracker staffAlertTracker;
    private ItemCooldownManager itemCooldownManager;
    private ItemUsageLimiter itemUsageLimiter;
    private WeaponWindupManager weaponWindupManager;
    private WorldGuardHook worldGuardHook;
    private SpawnProtectionManager spawnProtectionManager;
    private OldPvpManager oldPvpManager;
    private CpsTracker cpsTracker;
    private KillstreakManager killstreakManager;
    private BountyStore bountyStore;
    private CombatStatsStore combatStatsStore;
    private CombatTimerBossBarManager combatTimerBossBarManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.combatUtilsConfig = new CombatUtilsConfig(this);
        this.combatTracker = new CombatTracker();
        this.combatTagManager = new CombatTagManager();
        this.combatLogStore = new CombatLogStore(this);
        this.bossBarManager = new BossBarManager(this);
        this.staffAlertTracker = new StaffAlertTracker();
        this.itemCooldownManager = new ItemCooldownManager();
        this.itemUsageLimiter = new ItemUsageLimiter(combatTagManager);
        this.weaponWindupManager = new WeaponWindupManager();
        this.worldGuardHook = tryLoadWorldGuardHook();
        this.spawnProtectionManager = new SpawnProtectionManager(this);
        this.oldPvpManager = new OldPvpManager(this);
        this.cpsTracker = new CpsTracker();
        this.killstreakManager = new KillstreakManager();
        this.bountyStore = new BountyStore(this);
        this.combatStatsStore = new CombatStatsStore(this);
        this.combatTimerBossBarManager = new CombatTimerBossBarManager(this);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new DamageListener(this), this);
        pm.registerEvents(new PlayerConnectionListener(this), this);
        pm.registerEvents(new ItemRestrictionListener(this), this);
        pm.registerEvents(new CommandBlockListener(this), this);
        pm.registerEvents(new KnockbackListener(this), this);
        pm.registerEvents(new OldPvpListener(this), this);
        pm.registerEvents(new AntiCheatListener(this), this);
        pm.registerEvents(new DeathListener(this), this);
        pm.registerEvents(new RespawnListener(this), this);

        CombatUtilsCommand commandHandler = new CombatUtilsCommand(this);
        var command = getCommand("combatutils");
        if (command != null) {
            command.setExecutor(commandHandler);
            command.setTabCompleter(commandHandler);
        }

        // Periodic sweep to drop stale/expired combat data so memory doesn't grow unbounded.
        getServer().getScheduler().runTaskTimer(this, () ->
                combatTracker.purgeExpired(combatUtilsConfig.getCombatWindowMillis()), 20L * 30, 20L * 30);

        // CPS/autoclicker sampling - only checks players currently combat-tagged to reduce false positives.
        getServer().getScheduler().runTaskTimer(this, this::sampleCps, 20L, 20L);

        for (Player player : getServer().getOnlinePlayers()) {
            oldPvpManager.applyFor(player);
        }

        getLogger().info("CombatUtils enabled - max %d attacker(s) per victim within %ds. WorldGuard hook: %s"
                .formatted(combatUtilsConfig.getMaxAttackers(), combatUtilsConfig.getCombatWindowSeconds(),
                        worldGuardHook != null ? "active" : "not present"));
    }

    private void sampleCps() {
        if (!combatUtilsConfig.isCpsCheckEnabled()) {
            return;
        }
        for (Player player : getServer().getOnlinePlayers()) {
            if (!combatTagManager.isTagged(player.getUniqueId())) {
                continue;
            }
            boolean triggered = cpsTracker.sampleAndCheck(
                    player.getUniqueId(),
                    combatUtilsConfig.getCpsThreshold(),
                    combatUtilsConfig.getCpsSustainedSeconds(),
                    combatUtilsConfig.getCpsAlertCooldownMillis()
            );
            if (!triggered) {
                continue;
            }
            var alert = combatUtilsConfig.formatCustom("cps-alert",
                    "player", player.getName(), "cps", String.valueOf(cpsTracker.getCurrentCps(player.getUniqueId())));
            for (Player staff : getServer().getOnlinePlayers()) {
                if (staff.hasPermission(combatUtilsConfig.getStaffAlertPermission())) {
                    staff.sendMessage(alert);
                }
            }
        }
    }

    /** Only instantiates the WorldGuard-referencing class if WorldGuard is actually installed. */
    private WorldGuardHook tryLoadWorldGuardHook() {
        if (getServer().getPluginManager().getPlugin("WorldGuard") == null) {
            return null;
        }
        try {
            return new WorldGuardHook();
        } catch (Throwable t) {
            getLogger().warning("WorldGuard was found but the hook failed to load - WorldGuard PVP-flag checks are disabled. " + t);
            return null;
        }
    }

    @Override
    public void onDisable() {
        if (combatTracker != null) {
            combatTracker.clearAll();
        }
        if (combatTagManager != null) {
            combatTagManager.clearAll();
        }
        if (bossBarManager != null) {
            bossBarManager.hideAll();
        }
        if (staffAlertTracker != null) {
            staffAlertTracker.clearAll();
        }
        if (itemCooldownManager != null) {
            itemCooldownManager.clearAll();
        }
        if (itemUsageLimiter != null) {
            itemUsageLimiter.clearAll();
        }
        if (weaponWindupManager != null) {
            weaponWindupManager.clearAll();
        }
        if (spawnProtectionManager != null) {
            spawnProtectionManager.clearAll();
        }
        if (cpsTracker != null) {
            cpsTracker.clearAll();
        }
        if (killstreakManager != null) {
            killstreakManager.clearAll();
        }
        if (combatTimerBossBarManager != null) {
            combatTimerBossBarManager.stopAll();
        }
    }

    public CombatUtilsConfig getCombatUtilsConfig() {
        return combatUtilsConfig;
    }

    public CombatTracker getCombatTracker() {
        return combatTracker;
    }

    public CombatTagManager getCombatTagManager() {
        return combatTagManager;
    }

    public CombatLogStore getCombatLogStore() {
        return combatLogStore;
    }

    public BossBarManager getBossBarManager() {
        return bossBarManager;
    }

    public StaffAlertTracker getStaffAlertTracker() {
        return staffAlertTracker;
    }

    public ItemCooldownManager getItemCooldownManager() {
        return itemCooldownManager;
    }

    public ItemUsageLimiter getItemUsageLimiter() {
        return itemUsageLimiter;
    }

    public WeaponWindupManager getWeaponWindupManager() {
        return weaponWindupManager;
    }

    public WorldGuardHook getWorldGuardHook() {
        return worldGuardHook;
    }

    public SpawnProtectionManager getSpawnProtectionManager() {
        return spawnProtectionManager;
    }

    public OldPvpManager getOldPvpManager() {
        return oldPvpManager;
    }

    public CpsTracker getCpsTracker() {
        return cpsTracker;
    }

    public KillstreakManager getKillstreakManager() {
        return killstreakManager;
    }

    public BountyStore getBountyStore() {
        return bountyStore;
    }

    public CombatStatsStore getCombatStatsStore() {
        return combatStatsStore;
    }

    public CombatTimerBossBarManager getCombatTimerBossBarManager() {
        return combatTimerBossBarManager;
    }
}
