package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * This mod's JAWMS totals per online player, written when stats are set and read by the JAWMS
 * provider callback. Plain Java, so it can be tested without JAWMS.
 */
final class PlayerTotals {

    private final int size;
    private final Map<UUID, double[]> totals = new ConcurrentHashMap<UUID, double[]>();

    PlayerTotals(int size) {
        this.size = size;
    }

    /** Sets one total; returns true when it changed or the player had no totals yet. */
    boolean set(UUID player, int index, double total) {
        double[] values = totals.get(player);
        if (values == null) {
            values = new double[size];
            values[index] = total;
            totals.put(player, values);
            return true;
        }
        if (Double.compare(values[index], total) == 0) {
            return false;
        }
        values[index] = total;
        return true;
    }

    /** True once a stat was set for the player since they logged in. */
    boolean known(UUID player) {
        return totals.containsKey(player);
    }

    /** A copy; all 0 for a player with no totals. */
    double[] get(UUID player) {
        double[] values = totals.get(player);
        return values == null ? new double[size] : values.clone();
    }

    void forget(UUID player) {
        totals.remove(player);
    }
}
