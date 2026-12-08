package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.core.stat.ContributionTotals;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Sets this mod's contribution to every spendable stat of a player from the applied build and the
 * active mappings. It sets whole totals, never differences, so a refresh can run any number of
 * times. A stat that fails is turned off for the session; the other stats go on.
 *
 * <p>Must be called on the logical server thread.
 */
public final class ContributionService {

    private final YlsSavedData data;
    private final List<StatMapping> mappings;
    private final List<Stat> stats;
    private final DebugLog debug;
    private final Consumer<String> warnings;
    private final Set<String> disabled = new LinkedHashSet<String>();
    /** The totals last set per online player, for the debug view only. */
    private final Map<UUID, Map<String, Double>> lastTotals = new HashMap<UUID, Map<String, Double>>();

    /**
     * @param mappings the active mappings from {@link StatRegistry#activeMappings}
     * @param stats the spendable stats
     */
    public ContributionService(YlsSavedData data, List<StatMapping> mappings, List<Stat> stats, DebugLog debug, Consumer<String> warnings) {
        this.data = data;
        this.mappings = new ArrayList<StatMapping>(mappings);
        this.stats = new ArrayList<Stat>(stats);
        this.debug = debug;
        this.warnings = warnings;
    }

    /** Sets every contribution of {@code player}; {@code reason} names the trigger in the debug view. */
    public void refresh(EntityPlayerMP player, String reason) {
        refresh(player, player.getUniqueID(), player.getName(), reason);
    }

    /** Forgets the debug view's record of a player who left. */
    public void forget(UUID player) {
        lastTotals.remove(player);
    }

    void refresh(EntityPlayerMP player, UUID uuid, String name, String reason) {
        List<String> enabled = new ArrayList<String>();
        for (Stat stat : stats) {
            if (!disabled.contains(stat.id())) {
                enabled.add(stat.id());
            }
        }
        Map<String, Double> totals = ContributionTotals.of(data.appliedBuild(uuid), mappings, enabled);
        Map<String, Double> before = lastTotals.get(uuid);
        Map<String, Double> after = new LinkedHashMap<String, Double>();
        int nonzero = 0;
        for (Stat stat : stats) {
            Double total = totals.get(stat.id());
            if (total == null || !applyGuarded(stat, player, total)) {
                continue;
            }
            after.put(stat.id(), total);
            if (total != 0) {
                nonzero++;
            }
            Double previous = before == null ? null : before.get(stat.id());
            if (previous != null && previous.doubleValue() != total) {
                debug.log("contribution player=%s stat=%s total=%s previous=%s", name, stat.id(), total, previous);
            }
        }
        lastTotals.put(uuid, after);
        if (before == null) {
            // The provider may hold a value from an earlier session, so every total set now is a possible change.
            debug.log("contribution set player=%s totals=%s", name, after);
        }
        debug.log("contribution refresh player=%s reason=%s stats=%d nonzero=%d", name, reason, after.size(), nonzero);
    }

    /** Applies one total; on failure turns the stat off with one warning and returns false. */
    private boolean applyGuarded(Stat stat, EntityPlayerMP player, double total) {
        try {
            stat.apply(player, total);
            return true;
        } catch (RuntimeException | LinkageError e) {
            disabled.add(stat.id());
            List<String> affected = new ArrayList<String>();
            for (StatMapping mapping : mappings) {
                if (mapping.statId().equals(stat.id())) {
                    affected.add("'" + mapping.line() + "'");
                }
            }
            warnings.accept("Stat " + stat.id() + " is turned off until the server restarts: setting it failed with "
                    + e + ". Mappings that now do nothing: " + (affected.isEmpty() ? "none" : String.join(", ", affected)) + ".");
            return false;
        }
    }

    /** The IDs of the stats turned off after a failure. */
    public Set<String> disabled() {
        return new LinkedHashSet<String>(disabled);
    }
}
