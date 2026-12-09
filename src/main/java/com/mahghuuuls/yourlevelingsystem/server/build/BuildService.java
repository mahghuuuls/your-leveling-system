package com.mahghuuuls.yourlevelingsystem.server.build;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.build.Preset;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.build.Reconciliation;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.server.data.PlayerRecord;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The only way a player's applied build, presets and respec timers change. It checks each request
 * against the player's current budget, the attribute list and the respec timers at the current
 * server clock, commits it as one change, saves and tells the client. The altar session decides
 * whether the player still has access before it calls a method here.
 *
 * <p>Must be called on the logical server thread.
 */
public final class BuildService {

    private final RuleSet rules;
    private final YlsSavedData data;
    private final DebugLog debug;
    private final Consumer<UUID> onApplied;
    private final Consumer<UUID> onPresetsChanged;

    /**
     * @param onApplied        called after the applied build changes, to refresh the player's
     *                         contributions and send the new state
     * @param onPresetsChanged called after the presets or the favorites change, to send the new state
     */
    public BuildService(RuleSet rules, YlsSavedData data, DebugLog debug, Consumer<UUID> onApplied, Consumer<UUID> onPresetsChanged) {
        this.rules = rules;
        this.data = data;
        this.debug = debug;
        this.onApplied = onApplied;
        this.onPresetsChanged = onPresetsChanged;
    }

    public RuleSet rules() {
        return rules;
    }

    public Allocation applied(UUID player) {
        return data.player(player).applied();
    }

    public PresetList presets(UUID player) {
        return data.player(player).presets();
    }

    public RespecState respec(UUID player) {
        return data.player(player).respec();
    }

    /** The server clock in ticks, which every respec timer is measured on. */
    public long clock() {
        return data.serverClock();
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

    /**
     * Commits {@code proposed} as a respec (a reset or a preset load, with any points added on top).
     * It is refused during a cooldown, when it uses an unknown attribute or more points than the
     * budget, and when it equals the applied build. With no trial running it starts one, with the
     * build from before as the undo target and the cooldown end that follows; during a trial the
     * trial keeps its end and undo target.
     *
     * @param kind what was staged, for the debug line only
     */
    public BuildCheck applyRespec(UUID player, String playerName, Allocation proposed, String kind) {
        PlayerRecord record = data.player(player);
        Allocation before = record.applied();
        long now = data.serverClock();
        RespecState state = record.respec().settled(now);
        int budget = budget(player);
        BuildCheck check = state.respecAllowed(now)
                ? BuildRules.checkRespec(before, proposed, rules.attributeIds(), budget)
                : BuildCheck.COOLDOWN;
        if (check == BuildCheck.OK) {
            state = state.afterRespec(before, now, rules.trialTicks(), rules.cooldownTicks());
            data.setApplied(record, proposed);
            data.setRespec(record, state);
            onApplied.accept(player);
        }
        debug.log("build respec player=%s kind=%s result=%s before=%s proposed=%s budget=%d trialLeft=%d cooldownLeft=%d undo=%s",
                playerName, kind, check, before, proposed, budget, state.trialTicksLeft(now), state.cooldownTicksLeft(now), state.undo());
        return check;
    }

    /**
     * During a trial, restores the exact build from before the respec, ends the trial and starts
     * the cooldown. XP and levels stay; budget points the restored build does not use are unspent.
     * It is refused, and nothing changes, when the old build names an attribute that is no longer
     * configured or needs more points than the budget now.
     */
    public BuildCheck undo(UUID player, String playerName) {
        PlayerRecord record = data.player(player);
        Allocation before = record.applied();
        long now = data.serverClock();
        RespecState state = record.respec().settled(now);
        Allocation restored = state.undo();
        // A config change since the respec can leave the old build invalid; it is refused like Apply.
        BuildCheck check = state.undoAllowed(now)
                ? BuildRules.checkFit(restored, rules.attributeIds(), budget(player))
                : BuildCheck.NO_TRIAL;
        if (check == BuildCheck.OK) {
            state = state.afterUndo(now, rules.cooldownTicks());
            data.setApplied(record, restored);
            data.setRespec(record, state);
            onApplied.accept(player);
        }
        debug.log("build undo player=%s result=%s before=%s restored=%s budget=%d cooldownLeft=%d",
                playerName, check, before, check == BuildCheck.OK ? restored : null, budget(player), state.cooldownTicksLeft(now));
        return check;
    }

    /**
     * Brings every saved build in line with the current config, once at server start, for online
     * and offline players alike. Points in an attribute that is no longer configured become unspent
     * with a log warning. A build that still needs more points than the budget becomes fully
     * unspent, with a log warning, and the player is told at the next login. No trial or cooldown
     * starts; presets keep their points (a load checks them).
     *
     * <p>Call it only while no player is online: it changes saved builds without refreshing stat
     * contributions or syncing clients.
     *
     * @param nameOf a player's last known name, or null
     * @param warn   receives one line per change, for the server log
     * @return how many builds changed
     */
    public int reconcileAll(Function<UUID, String> nameOf, Consumer<String> warn) {
        int changed = 0;
        // A copy, so the loop stays safe even if a budget lookup adds a record.
        for (PlayerRecord record : new ArrayList<PlayerRecord>(data.players())) {
            int budget = budget(record.uuid());
            Reconciliation result = Reconciliation.of(record.applied(), rules.attributeIds(), budget);
            if (!result.changed()) {
                continue;
            }
            String name = nameOf.apply(record.uuid());
            String who = describe(record.uuid(), name);
            for (Map.Entry<String, Integer> entry : result.removed().entrySet()) {
                warn.accept(String.format("%s: %d points in the removed attribute '%s' are now unspent",
                        who, entry.getValue(), entry.getKey()));
            }
            if (result.reset()) {
                warn.accept(String.format("%s: the build needs more points than the budget of %d now; every point is now unspent",
                        who, budget));
                data.setResetNotice(record, true);
            }
            data.setApplied(record, result.after());
            changed++;
            debug.log("build reconcile player=%s before=%s after=%s removed=%s reset=%s budget=%d",
                    name == null ? record.uuid() : name, result.before(), result.after(), result.removed(), result.reset(), budget);
        }
        return changed;
    }

    /**
     * True, once, when a config change reset the player's whole build since they were last told.
     * The login handler calls this and sends the chat message.
     */
    public boolean takeResetNotice(UUID player) {
        PlayerRecord record = data.player(player);
        if (!record.resetNoticePending()) {
            return false;
        }
        data.setResetNotice(record, false);
        return true;
    }

    private static String describe(UUID player, String name) {
        return name == null ? "Player " + player : "Player " + name + " (" + player + ")";
    }

    /** Saves the applied build as a new preset named {@code name}. */
    public BuildCheck savePreset(UUID player, String playerName, String name) {
        PlayerRecord record = data.player(player);
        return changePresets(record, playerName, "save", name, record.presets().save(name, record.applied(), rules.maxPresetsPerPlayer()));
    }

    public BuildCheck renamePreset(UUID player, String playerName, String name, String newName) {
        PlayerRecord record = data.player(player);
        return changePresets(record, playerName, "rename to '" + newName + "'", name, record.presets().rename(name, newName));
    }

    /** Replaces a preset's points with the applied build. */
    public BuildCheck overwritePreset(UUID player, String playerName, String name) {
        PlayerRecord record = data.player(player);
        return changePresets(record, playerName, "overwrite", name, record.presets().overwrite(name, record.applied()));
    }

    public BuildCheck deletePreset(UUID player, String playerName, String name) {
        PlayerRecord record = data.player(player);
        return changePresets(record, playerName, "delete", name, record.presets().delete(name));
    }

    public Favorites favorites(UUID player) {
        return data.player(player).favorites();
    }

    /**
     * Pins {@code statId} to the player's Overview, or unpins it when it is pinned. Pinning needs
     * {@code available}: a stat the server can show now. The build and the presets never change.
     *
     * @return true when the favorites changed
     */
    public boolean toggleFavorite(UUID player, String playerName, String statId, boolean available) {
        PlayerRecord record = data.player(player);
        Favorites before = record.favorites();
        Favorites after = before.toggle(statId, available);
        boolean changed = !after.equals(before);
        if (changed) {
            data.setFavorites(record, after);
            onPresetsChanged.accept(record.uuid());
        }
        debug.log("favorite toggle player=%s stat=%s available=%s changed=%s favorites=%s", playerName, statId, available, changed, after);
        return changed;
    }

    /** The player's preset with this name, or null. */
    public Preset preset(UUID player, String name) {
        return data.player(player).presets().find(name);
    }

    private BuildCheck changePresets(PlayerRecord record, String playerName, String action, String name, PresetList.Change change) {
        if (change.check() == BuildCheck.OK) {
            data.setPresets(record, change.list());
            onPresetsChanged.accept(record.uuid());
        }
        debug.log("preset %s player=%s name='%s' result=%s presets=%s", action, playerName, name, change.check(), change.list());
        return change.check();
    }
}
