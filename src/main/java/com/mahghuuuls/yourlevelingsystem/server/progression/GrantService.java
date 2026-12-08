package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.server.data.ProgressionPool;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;

import java.util.function.Consumer;

/**
 * The only way custom XP changes. Commands, the Java API and the vanilla XP source all build a
 * {@link GrantRequest}; this service picks the pool, applies the grant key rule, saves, tells
 * clients and writes the debug line.
 *
 * <p>Must be called on the logical server thread.
 */
public final class GrantService {

    private final RuleSet rules;
    private final YlsSavedData data;
    private final DebugLog debug;
    private final Consumer<GrantResult> onCounted;

    /**
     * @param onCounted called after a counted grant is saved, to send the new state to clients
     */
    public GrantService(RuleSet rules, YlsSavedData data, DebugLog debug, Consumer<GrantResult> onCounted) {
        this.rules = rules;
        this.data = data;
        this.debug = debug;
        this.onCounted = onCounted;
    }

    /**
     * @param source what asked for the grant; it only labels the debug line
     */
    public GrantResult grant(GrantRequest request, GrantSource source) {
        GrantResult result = apply(request);
        if (result.outcome() == GrantResult.Outcome.COUNTED) {
            onCounted.accept(result);
        }
        writeDebugLine(result, source);
        return result;
    }

    private GrantResult apply(GrantRequest request) {
        if (request.amount() <= 0) {
            return CompletedGrant.refused(request, "The amount must be a positive whole number.");
        }
        boolean shared = rules.sharedProgression();
        if (!shared && request.player() != null && !data.hasPlayer(request.player())) {
            return CompletedGrant.refused(request, "Player " + request.player() + " has never joined this world.");
        }
        ProgressionPool pool = data.livePool(shared, request.player());
        if (pool == null) {
            return CompletedGrant.refused(request, "Shared progression is off, so a grant must name a player.");
        }
        if (request.key() != null && pool.isKeyUsed(request.key())) {
            LevelProgress progress = rules.progression().progress(pool.xp());
            return CompletedGrant.ignoredRepeat(request, shared, progress.totalXp(), progress.level());
        }
        long counted = data.addXp(pool, request.amount(), request.key());
        LevelProgress progress = rules.progression().progress(pool.xp());
        return CompletedGrant.counted(request, shared, counted, progress.totalXp(), progress.level());
    }

    private void writeDebugLine(GrantResult result, GrantSource source) {
        if (!debug.enabled()) {
            return;
        }
        GrantRequest request = result.request();
        String destination = result.outcome() == GrantResult.Outcome.REFUSED ? "none"
                : result.sharedPool() ? "shared" : "player " + request.player();
        String key = request.key() == null ? "none" : request.key();
        switch (result.outcome()) {
            case COUNTED:
                debug.log("grant source=%s amount=%d destination=%s key=%s result=counted counted=%d level=%d xp=%d",
                        source.label(), request.amount(), destination, key, result.counted(), result.level(), result.totalXp());
                break;
            case IGNORED_REPEAT:
                debug.log("grant source=%s amount=%d destination=%s key=%s result=ignored level=%d xp=%d",
                        source.label(), request.amount(), destination, key, result.level(), result.totalXp());
                break;
            default:
                debug.log("grant source=%s amount=%d destination=%s key=%s result=refused reason=\"%s\"",
                        source.label(), request.amount(), destination, key, result.refusalReason());
                break;
        }
    }
}
