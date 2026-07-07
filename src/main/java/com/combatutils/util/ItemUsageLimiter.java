package com.combatutils.util;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Caps how many times a player can use a given item within a single combat
 * "session". A session is considered active for as long as
 * {@link CombatTagManager#isTagged(UUID)} is true for the player; once they
 * fall out of combat, their counts reset on the next use.
 */
public final class ItemUsageLimiter {

    private final CombatTagManager combatTagManager;
    private final Map<UUID, Map<Material, Integer>> usesThisFight = new HashMap<>();

    public ItemUsageLimiter(CombatTagManager combatTagManager) {
        this.combatTagManager = combatTagManager;
    }

    /** Returns true if using this item now would exceed the configured per-fight limit. */
    public boolean wouldExceedLimit(UUID uuid, Material material, int limit) {
        if (!combatTagManager.isTagged(uuid)) {
            usesThisFight.remove(uuid);
        }
        Map<Material, Integer> counts = usesThisFight.get(uuid);
        int current = counts == null ? 0 : counts.getOrDefault(material, 0);
        return current >= limit;
    }

    public void recordUse(UUID uuid, Material material) {
        usesThisFight.computeIfAbsent(uuid, k -> new HashMap<>())
                .merge(material, 1, Integer::sum);
    }

    public void clearPlayer(UUID uuid) {
        usesThisFight.remove(uuid);
    }

    public void clearAll() {
        usesThisFight.clear();
    }
}
