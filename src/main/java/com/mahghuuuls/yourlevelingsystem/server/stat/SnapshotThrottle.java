package com.mahghuuuls.yourlevelingsystem.server.stat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * At most one sheet answer per player in each window of server ticks. A request inside the window
 * is kept and answered when the window ends, so no request goes without an answer. Keeps entries
 * only for players answered within the last window or waiting for an answer.
 */
final class SnapshotThrottle {

    private final long interval;
    private final Map<UUID, Long> lastAnswer = new HashMap<UUID, Long>();
    private final Set<UUID> waiting = new LinkedHashSet<UUID>();

    SnapshotThrottle(long interval) {
        this.interval = interval;
    }

    /** True when {@code player} is answered now; false when the answer waits for {@link #due}. */
    boolean request(UUID player, long now) {
        if (ready(lastAnswer.get(player), now)) {
            lastAnswer.put(player, now);
            waiting.remove(player);
            return true;
        }
        waiting.add(player);
        return false;
    }

    /** The waiting players whose window has ended, each counted as answered now. */
    List<UUID> due(long now) {
        List<UUID> due = new ArrayList<UUID>();
        for (Iterator<UUID> it = waiting.iterator(); it.hasNext();) {
            UUID player = it.next();
            if (ready(lastAnswer.get(player), now)) {
                it.remove();
                lastAnswer.put(player, now);
                due.add(player);
            }
        }
        lastAnswer.entrySet().removeIf(entry -> !waiting.contains(entry.getKey()) && ready(entry.getValue(), now));
        return due;
    }

    void forget(UUID player) {
        lastAnswer.remove(player);
        waiting.remove(player);
    }

    /** Players with an entry: answered within the window or waiting. */
    int tracked() {
        Set<UUID> all = new LinkedHashSet<UUID>(lastAnswer.keySet());
        all.addAll(waiting);
        return all.size();
    }

    /** A clock behind the last answer (another world's data) counts as a new window. */
    private boolean ready(Long last, long now) {
        return last == null || now < last || now - last >= interval;
    }
}
