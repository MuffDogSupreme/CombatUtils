package com.combatutils.util;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks per-player, per-item-type last-use timestamps for the item cooldown system. */
public final class ItemCooldownManager {

    private final Map<UUID, Map<Material, Long>> lastUse = new HashMap<>();

    /** Returns remaining cooldown in seconds (0 if usable now). */
    public long getRemainingSeconds(UUID uuid, Material material, long cooldownSeconds) {
        Map<Material, Long> playerData = lastUse.get(uuid);
        if (playerData == null) {
            return 0;
        }
        Long last = playerData.get(material);
        if (last == null) {
            return 0;
        }
        long elapsedMillis = System.currentTimeMillis() - last;
        long remainingMillis = (cooldownSeconds * 1000L) - elapsedMillis;
        return remainingMillis <= 0 ? 0 : (remainingMillis + 999) / 1000;
    }

    public void recordUse(UUID uuid, Material material) {
        lastUse.computeIfAbsent(uuid, k -> new HashMap<>()).put(material, System.currentTimeMillis());
    }

    public void clearPlayer(UUID uuid) {
        lastUse.remove(uuid);
    }

    public void clearAll() {
        lastUse.clear();
    }
}
