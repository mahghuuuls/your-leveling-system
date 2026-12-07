package com.mahghuuuls.yourlevelingsystem.server.build;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.server.data.PlayerRecord;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * The only way a player's applied build changes. It checks a proposed build against the player's
 * current budget and the attribute list, commits it as one change, saves and tells the client.
 * The altar session decides whether the player still has access before it calls {@link #apply}.
 *
 * <p>Must be called on the logical server thread.
 */
public final class BuildService {

    private final RuleSet rules;
    private final YlsSavedData data;
    private final DebugLog debug;
    private final Consumer<UUID> onApplied;

    /**
     * @param onApplied called after a build is committed, to send the new state to the player
     */
    public BuildService(RuleSet rules, YlsSavedData data, DebugLog debug, Consumer<UUID> onApplied) {
        this.rules = rules;
        this.data = data;
        this.debug = debug;
        this.onApplied = onApplied;
    }

    public RuleSet rules() {
        return rules;
    }

    public Allocation applied(UUID player) {
        return data.player(player).applied();
    }

    /** Level, XP and budget of the pool the player sees. */
    public LevelProgress progress(UUID player) {
        return rules.progression().progress(data.livePool(rules.sharedProgression(), player).xp());
    }

    /** XP of the pool the player sees; cheap enough to compare every tick. */
    public long poolXp(UUID player) {
        return data.livePool(rules.sharedProgression(), player).xp();
    }

    /** The player's current point budget. */
    public int budget(UUID player) {
        return progress(player).budget();
    }

    /**
     * Commits {@code proposed} as the player's applied build when it passes the spend rules at the
     * current budget. On any other outcome nothing changes.
     */
    public BuildCheck apply(UUID player, String playerName, Allocation proposed) {
        PlayerRecord record = data.player(player);
        Allocation before = record.applied();
        int budget = budget(player);
        BuildCheck check = BuildRules.checkSpend(before, proposed, rules.attributeIds(), budget);
        if (check == BuildCheck.OK) {
            data.setApplied(record, proposed);
            onApplied.accept(player);
        }
        debug.log("build apply player=%s result=%s before=%s proposed=%s budget=%d",
                playerName, check, before, proposed, budget);
        return check;
    }
}
