package com.mahghuuuls.yourlevelingsystem.server.data;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Custom XP and used grant keys of one progression pool: the shared pool or one player's pool. */
public final class ProgressionPool {

    private long xp;
    private final Set<String> usedKeys = new LinkedHashSet<String>();

    public long xp() {
        return xp;
    }

    public boolean isKeyUsed(String key) {
        return usedKeys.contains(key);
    }

    public Set<String> usedKeys() {
        return Collections.unmodifiableSet(usedKeys);
    }

    /**
     * Adds XP, saturating at {@code Long.MAX_VALUE}, and records {@code key} as used when it is not
     * null. Returns the XP actually added.
     */
    long add(long amount, String key) {
        long before = xp;
        long sum = xp + amount;
        xp = sum < xp ? Long.MAX_VALUE : sum;
        if (key != null) {
            usedKeys.add(key);
        }
        return xp - before;
    }

    void load(long xp, Iterable<String> keys) {
        this.xp = Math.max(0, xp);
        usedKeys.clear();
        for (String key : keys) {
            usedKeys.add(key);
        }
    }
}
