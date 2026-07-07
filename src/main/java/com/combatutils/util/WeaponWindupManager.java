package com.combatutils.util;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Enforces an extra "wind-up"/reload delay after a heavy weapon (mace, trident)
 * is used, on top of vanilla attack cooldown.
 */
public final class WeaponWindupManager {

    private final Map<UUID, Map<Material, Long>> lastUse = new HashMap<>();

    /** Returns remaining wind-up time in seconds (0 if the weapon is ready). */
    public double getRemainingSeconds(UUID uuid, Material weapon, double waitSeconds) {
        Map<Material, Long> playerData = lastUse.get(uuid);
        if (playerData == null) {
            return 0;
        }
        Long last = playerData.get(weapon);
        if (last == null) {
            return 0;
        }
        double elapsedSeconds = (System.currentTimeMillis() - last) / 1000.0;
        double remaining = waitSeconds - elapsedSeconds;
        return remaining <= 0 ? 0 : remaining;
    }

    public void recordUse(UUID uuid, Material weapon) {
        lastUse.computeIfAbsent(uuid, k -> new HashMap<>()).put(weapon, System.currentTimeMillis());
    }

    public void clearPlayer(UUID uuid) {
        lastUse.remove(uuid);
    }

    public void clearAll() {
        lastUse.clear();
    }
}
