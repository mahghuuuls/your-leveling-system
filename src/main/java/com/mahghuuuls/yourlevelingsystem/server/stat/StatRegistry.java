package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatIds;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Every stat registered through the public API, for the whole game session. Registration is open
 * during mod loading and closes when the first server starts. It also knows which integration
 * providers are absent, so a mapping to an absent mod gets a clear warning.
 */
public final class StatRegistry implements YourLevelingSystemApi.Backend {

    private final Map<String, Stat> stats = new LinkedHashMap<String, Stat>();
    /** Why each unavailable provider is unavailable, as a sentence part such as "JAWMS is not installed". */
    private final Map<String, String> unavailableProviders = new LinkedHashMap<String, String>();
    private boolean closed;

    @Override
    public synchronized void registerStat(Stat stat) {
        if (closed) {
            throw new IllegalStateException("stat registration is closed; register during initialization or post-initialization");
        }
        if (stat == null) {
            throw new IllegalArgumentException("the stat is null");
        }
        String id = stat.id();
        if (!StatIds.isValid(id)) {
            throw new IllegalArgumentException("the stat ID '" + id + "' is not provider:stat in lower case letters, digits and _");
        }
        if (stats.containsKey(id)) {
            throw new IllegalArgumentException("a stat with the ID '" + id + "' is already registered");
        }
        if (stat.displayName() == null || stat.displayName().isEmpty()) {
            throw new IllegalArgumentException("the stat '" + id + "' has no display name");
        }
        if (stat.kind() == null) {
            throw new IllegalArgumentException("the stat '" + id + "' has no kind");
        }
        stats.put(id, stat);
    }

    /**
     * Records that the stats of the namespace {@code provider} cannot be had, so mappings to them
     * are reported with {@code reason} (for example "JAWMS is not installed") instead of as unknown.
     */
    public synchronized void markProviderUnavailable(String provider, String reason) {
        unavailableProviders.put(provider, reason);
    }

    /** Removes every stat whose ID starts with {@code provider:}, after its registration failed. */
    public synchronized void removeProvider(String provider) {
        stats.keySet().removeIf(id -> id.startsWith(provider + ":"));
    }

    /** Ends registration. Called when a server starts; later registrations throw. */
    public synchronized void close() {
        closed = true;
    }

    public synchronized Stat get(String id) {
        return stats.get(id);
    }

    public synchronized Collection<Stat> all() {
        return Collections.unmodifiableList(new ArrayList<Stat>(stats.values()));
    }

    /** The spendable stats, in registration order. */
    public synchronized List<Stat> spendable() {
        List<Stat> result = new ArrayList<Stat>();
        for (Stat stat : stats.values()) {
            if (stat.kind() == StatKind.SPENDABLE) {
                result.add(stat);
            }
        }
        return result;
    }

    /**
     * The mappings that can work: their stat is registered and spendable. Each other mapping is
     * left out with one warning that quotes its line and gives the reason. The loader has already
     * removed repeated lines, so each line is named once.
     */
    public synchronized List<StatMapping> activeMappings(List<StatMapping> mappings, Consumer<String> warnings) {
        List<StatMapping> active = new ArrayList<StatMapping>();
        for (StatMapping mapping : mappings) {
            String problem = problem(mapping.statId());
            if (problem == null) {
                active.add(mapping);
            } else {
                warnings.accept("Config mappings.mappings line '" + mapping.line() + "' is skipped: " + problem + ".");
            }
        }
        return active;
    }

    private String problem(String statId) {
        Stat stat = stats.get(statId);
        if (stat != null) {
            return stat.kind() == StatKind.SPENDABLE ? null : "the stat " + statId + " is display-only";
        }
        String reason = unavailableProviders.get(StatIds.provider(statId));
        if (reason != null) {
            return reason + ", so the stat " + statId + " is not available";
        }
        return "no installed mod provides the stat " + statId;
    }
}
