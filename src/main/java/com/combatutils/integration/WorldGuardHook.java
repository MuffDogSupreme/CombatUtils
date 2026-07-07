package com.combatutils.integration;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;

/**
 * Thin wrapper around the WorldGuard API. Only ever instantiated when the
 * WorldGuard plugin is confirmed present on the server (see
 * {@link com.combatutils.CombatUtils#onEnable()}), so referencing WorldGuard
 * classes here is safe.
 */
public final class WorldGuardHook {

    /** Returns false if the WorldGuard PVP flag denies combat at this location. */
    public boolean isPvpAllowed(Location location) {
        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        StateFlag.State state = query.queryState(BukkitAdapter.adapt(location), (com.sk89q.worldguard.LocalPlayer) null, Flags.PVP);
        return state != StateFlag.State.DENY;
    }
}
