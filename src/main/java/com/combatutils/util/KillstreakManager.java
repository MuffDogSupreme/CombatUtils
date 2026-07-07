package com.combatutils.util;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks consecutive kills per player, reset on death. */
public final class KillstreakManager {

    private final Map<UUID, Integer> streaks = new HashMap<>();

    /** Records a kill and returns the player's new streak count. */
    public int incrementStreak(UUID killer) {
        return streaks.merge(killer, 1, Integer::sum);
    }

    public int getStreak(UUID uuid) {
        return streaks.getOrDefault(uuid, 0);
    }

    public void resetStreak(UUID uuid) {
        streaks.remove(uuid);
    }

    public void clearAll() {
        streaks.clear();
    }
}
