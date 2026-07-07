package com.combatutils.util;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks which players are currently "in combat" for combat-log punishment purposes. */
public final class CombatTagManager {

    private final Map<UUID, Long> tagged = new HashMap<>();

    public void tag(UUID uuid, long durationMillis) {
        tagged.put(uuid, System.currentTimeMillis() + durationMillis);
    }

    public boolean isTagged(UUID uuid) {
        Long expiry = tagged.get(uuid);
        if (expiry == null) {
            return false;
        }
        if (System.currentTimeMillis() > expiry) {
            tagged.remove(uuid);
            return false;
        }
        return true;
    }

    public long remainingSeconds(UUID uuid) {
        Long expiry = tagged.get(uuid);
        if (expiry == null) {
            return 0;
        }
        return Math.max(0, (expiry - System.currentTimeMillis()) / 1000);
    }

    public void clear(UUID uuid) {
        tagged.remove(uuid);
    }

    public void clearAll() {
        tagged.clear();
    }
}
