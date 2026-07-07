package com.combatutils.util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Records left-click (arm swing) timestamps and flags sustained abnormally-high click rates. */
public final class CpsTracker {

    private final Map<UUID, Deque<Long>> swings = new HashMap<>();
    private final Map<UUID, Integer> consecutiveHighSeconds = new HashMap<>();
    private final Map<UUID, Long> lastAlertTime = new HashMap<>();

    public void recordSwing(UUID uuid) {
        swings.computeIfAbsent(uuid, k -> new ArrayDeque<>()).addLast(System.currentTimeMillis());
    }

    public int getCurrentCps(UUID uuid) {
        long now = System.currentTimeMillis();
        Deque<Long> times = swings.get(uuid);
        if (times == null) {
            return 0;
        }
        while (!times.isEmpty() && now - times.peekFirst() > 1000) {
            times.pollFirst();
        }
        return times.size();
    }

    /** Called roughly once per second per tracked player. Returns true when an alert should fire. */
    public boolean sampleAndCheck(UUID uuid, int thresholdCps, int sustainedSeconds, long alertCooldownMillis) {
        int cps = getCurrentCps(uuid);
        long now = System.currentTimeMillis();

        if (cps >= thresholdCps) {
            int streak = consecutiveHighSeconds.merge(uuid, 1, Integer::sum);
            if (streak >= sustainedSeconds) {
                Long last = lastAlertTime.get(uuid);
                if (last == null || now - last > alertCooldownMillis) {
                    lastAlertTime.put(uuid, now);
                    consecutiveHighSeconds.put(uuid, 0);
                    return true;
                }
            }
        } else {
            consecutiveHighSeconds.put(uuid, 0);
        }
        return false;
    }

    public void clearPlayer(UUID uuid) {
        swings.remove(uuid);
        consecutiveHighSeconds.remove(uuid);
        lastAlertTime.remove(uuid);
    }

    public void clearAll() {
        swings.clear();
        consecutiveHighSeconds.clear();
        lastAlertTime.clear();
    }
}
