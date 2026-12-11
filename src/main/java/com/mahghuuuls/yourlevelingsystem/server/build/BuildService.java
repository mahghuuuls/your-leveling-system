package com.mahghuuuls.yourlevelingsystem.server.build;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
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
 * The only way a player's build slots, applied build and respec cooldown change. It checks each request
 * against the player's current budget, the attribute list and the respec cooldown at the current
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
    private final Consumer<UUID> onRecordChanged;

    /**
     * @param onApplied        called after the applied build changes, to refresh the player's
     *                         contributions and send the new state
     * @param onRecordChanged  called after the favorites change, to send the new state
     */
    public BuildService(RuleSet rules, YlsSavedData data, DebugLog debug, Consumer<UUID> onApplied, Consumer<UUID> onRecordChanged) {
        this.rules = rules;
        this.data = data;
        this.debug = debug;
        this.onApplied = onApplied;
        this.onRecordChanged = onRecordChanged;
    }

    public RuleSet rules() {
        return rules;
    }

    public Allocation applied(UUID player) {
        return data.player(player).applied();
    }

    public BuildSlots slots(UUID player) {
        return data.player(player).slots();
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
     * Commits {@code proposed} into build slot {@code slot}, which becomes the selected slot and
     * so the applied build. When {@code proposed} lowers any attribute of the applied build it is a
     * respec: refused during the cooldown, and it starts the cooldown. Otherwise it may only add
     * points to the applied build, or switch to another slot that takes no points back. Every
     * attribute must be known and the build must fit the current budget. On any other outcome
     * nothing changes.
     *
     * @param kind what was staged, for the debug line only
     */
    public BuildCheck apply(UUID player, String playerName, int slot, Allocation proposed, String kind) {
        PlayerRecord record = data.player(player);
        BuildSlots slots = record.slots();
        Allocation before = slots.applied();
        long now = data.serverClock();
        RespecState state = record.respec().settled(now);
        int budget = budget(player);
        boolean respec = BuildRules.lowersAny(before, proposed);
        BuildCheck check;
        if (!BuildSlots.isSlot(slot)) {
            check = BuildCheck.NO_SUCH_SLOT;
        } else if (respec) {
            check = state.respecAllowed(now)
                    ? BuildRules.checkRespec(before, proposed, rules.attributeIds(), budget)
                    : BuildCheck.COOLDOWN;
        } else if (slot != slots.selected()) {
            // A switch that takes no points back is allowed even when the build stays the same.
            check = BuildRules.checkFit(proposed, rules.attributeIds(), budget);
        } else {
            check = BuildRules.checkSpend(before, proposed, rules.attributeIds(), budget);
        }
        if (check == BuildCheck.OK) {
            if (respec) {
                state = state.afterRespec(now, rules.cooldownTicks());
                data.setRespec(record, state);
            }
            data.setSlots(record, slots.withApplied(slot, proposed));
            onApplied.accept(player);
        }
        debug.log("build apply player=%s kind=%s slot=%d respec=%s result=%s before=%s proposed=%s budget=%d cooldownLeft=%d",
                playerName, kind, slot + 1, respec, check, before, proposed, budget, state.cooldownTicksLeft(now));
        return check;
    }

    /**
     * Brings every saved build in line with the current config, once at server start, for online
     * and offline players alike. Points in an attribute that is no longer configured become unspent
     * with a log warning. A build that still needs more points than the budget becomes fully
     * unspent, with a log warning, and the player is told at the next login. No cooldown
     * starts. The other build slots lose their points in removed attributes too; a slot that no
     * longer fits the budget keeps its points (Apply checks them).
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
            BuildSlots slots = record.slots();
            BuildSlots after = slots;
            String name = nameOf.apply(record.uuid());
            String who = describe(record.uuid(), name);
            for (int index = 0; index < BuildSlots.COUNT; index++) {
                boolean selected = index == slots.selected();
                // Only the applied build must fit the budget now; another slot is checked when it is applied.
                Reconciliation result = Reconciliation.of(slots.slot(index), rules.attributeIds(), selected ? budget : Integer.MAX_VALUE);
                if (!result.changed()) {
                    continue;
                }
                for (Map.Entry<String, Integer> entry : result.removed().entrySet()) {
                    warn.accept(selected
                            ? String.format("%s: %d points in the removed attribute '%s' are now unspent", who, entry.getValue(), entry.getKey())
                            : String.format("%s: %d points in the removed attribute '%s' were dropped from build slot %d", who, entry.getValue(), entry.getKey(), index + 1));
                }
                if (result.reset()) {
                    warn.accept(String.format("%s: the build needs more points than the budget of %d now; every point is now unspent",
                            who, budget));
                    data.setResetNotice(record, true);
                }
                after = after.withSlot(index, result.after());
                debug.log("build reconcile player=%s slot=%d before=%s after=%s removed=%s reset=%s budget=%d",
                        name == null ? record.uuid() : name, index + 1, result.before(), result.after(), result.removed(), result.reset(), budget);
            }
            if (after.equals(slots)) {
                continue;
            }
            data.setSlots(record, after);
            changed++;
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

    public Favorites favorites(UUID player) {
        return data.player(player).favorites();
    }

    /**
     * Pins {@code statId} to the player's Overview, or unpins it when it is pinned. Pinning needs
     * {@code available}: a stat the server can show now. The build slots never change.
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
            onRecordChanged.accept(record.uuid());
        }
        debug.log("favorite toggle player=%s stat=%s available=%s changed=%s favorites=%s", playerName, statId, available, changed, after);
        return changed;
    }
}
