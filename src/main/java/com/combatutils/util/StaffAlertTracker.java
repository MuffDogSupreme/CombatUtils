package com.combatutils.util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Counts how many times a specific attacker has been blocked from hitting a
 * specific victim within a rolling window, so staff can be pinged to
 * manually intervene against repeat offenders (no automated punishment).
 */
public final class StaffAlertTracker {

    private final Map<String, Deque<Long>> attempts = new HashMap<>();

    /** Records a blocked attempt and returns true once the threshold is reached (and resets the counter). */
    public boolean recordAndCheckThreshold(UUID attacker, UUID victim, int threshold, long windowMillis) {
        String key = attacker + ":" + victim;
        Deque<Long> times = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        long now = System.currentTimeMillis();
        times.addLast(now);
        while (!times.isEmpty() && now - times.peekFirst() > windowMillis) {
            times.pollFirst();
        }
        if (times.size() >= threshold) {
            attempts.remove(key);
            return true;
        }
        return false;
    }

    public void clearAll() {
        attempts.clear();
    }
}
