package com.combatutils.util;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks, per victim, which distinct attackers have hit them recently.
 * All access happens on the main server thread (event handlers + a sync
 * cleanup task), so no synchronization is needed.
 */
public final class CombatTracker {

    private final Map<UUID, Map<UUID, Long>> engagements = new HashMap<>();

    /**
     * Registers a hit from {@code attacker} on {@code victim}.
     *
     * @return true if the hit is allowed (attacker already held a slot, or a
     *         free slot was available), false if the victim already has
     *         {@code maxAttackers} distinct attackers engaged.
     */
    public boolean registerHit(UUID victim, UUID attacker, int maxAttackers, long windowMillis) {
        long now = System.currentTimeMillis();
        Map<UUID, Long> attackers = engagements.computeIfAbsent(victim, k -> new HashMap<>());
        purgeStale(attackers, now, windowMillis);

        if (attackers.containsKey(attacker)) {
            attackers.put(attacker, now);
            return true;
        }

        if (attackers.size() < maxAttackers) {
            attackers.put(attacker, now);
            return true;
        }

        return false;
    }

    public int activeAttackerCount(UUID victim, long windowMillis) {
        Map<UUID, Long> attackers = engagements.get(victim);
        if (attackers == null) {
            return 0;
        }
        purgeStale(attackers, System.currentTimeMillis(), windowMillis);
        return attackers.size();
    }

    /** Returns true if {@code attacker} is currently one of {@code victim}'s active (non-stale) attackers. */
    public boolean isEngagedAttacker(UUID victim, UUID attacker, long windowMillis) {
        Map<UUID, Long> attackers = engagements.get(victim);
        if (attackers == null) {
            return false;
        }
        purgeStale(attackers, System.currentTimeMillis(), windowMillis);
        return attackers.containsKey(attacker);
    }

    /** Removes all engagement data involving this player, e.g. on quit. */
    public void clearPlayer(UUID uuid) {
        engagements.remove(uuid);
        for (Map<UUID, Long> attackers : engagements.values()) {
            attackers.remove(uuid);
        }
    }

    public void clearAll() {
        engagements.clear();
    }

    /** Periodic sweep to drop stale/empty entries so memory doesn't grow unbounded. */
    public void purgeExpired(long windowMillis) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Map<UUID, Long>>> it = engagements.entrySet().iterator();
        while (it.hasNext()) {
            Map<UUID, Long> attackers = it.next().getValue();
            purgeStale(attackers, now, windowMillis);
            if (attackers.isEmpty()) {
                it.remove();
            }
        }
    }

    private void purgeStale(Map<UUID, Long> attackers, long now, long windowMillis) {
        attackers.entrySet().removeIf(e -> now - e.getValue() > windowMillis);
    }
}
