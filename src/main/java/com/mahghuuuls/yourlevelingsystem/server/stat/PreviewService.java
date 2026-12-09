package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.stat.ContributionTotals;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The altar's stat preview: for each stat whose contribution the staged build changes, the value now
 * and after Apply. Each stat computes its own values ({@link Stat#preview}); this class only picks
 * the affected stats and falls back to the contribution when a stat's preview fails. It changes
 * nothing. Must be called on the logical server thread.
 */
public final class PreviewService {

    private final List<StatMapping> mappings;
    private final List<Stat> stats;
    private final Supplier<Set<String>> disabled;
    private final DebugLog debug;
    private final Consumer<String> warnings;
    private final Set<String> warned = new HashSet<String>();

    /**
     * @param mappings the active mappings, as the contribution service has them
     * @param stats    the spendable stats
     * @param disabled the stats turned off for the session
     */
    public PreviewService(List<StatMapping> mappings, List<Stat> stats, Supplier<Set<String>> disabled, DebugLog debug,
            Consumer<String> warnings) {
        this.mappings = new ArrayList<StatMapping>(mappings);
        this.stats = new ArrayList<Stat>(stats);
        this.disabled = disabled;
        this.debug = debug;
        this.warnings = warnings;
    }

    /**
     * The affected stats, in registration order; empty when the staged build changes no contribution.
     *
     * @param name the player's name, for the debug view
     */
    public List<PreviewLine> preview(EntityPlayerMP player, String name, Allocation applied, Allocation staged) {
        List<String> enabled = enabledIds();
        Map<String, Double> current = ContributionTotals.of(applied, mappings, enabled);
        Map<String, Double> proposed = ContributionTotals.of(staged, mappings, enabled);
        List<PreviewLine> lines = new ArrayList<PreviewLine>();
        if (current.equals(proposed)) {
            return Collections.unmodifiableList(lines);
        }
        Set<String> mapped = new HashSet<String>();
        for (StatMapping mapping : mappings) {
            mapped.add(mapping.statId());
        }
        for (Stat stat : stats) {
            Double now = current.get(stat.id());
            Double next = proposed.get(stat.id());
            boolean ownChange = now != null && next != null && now.doubleValue() != next.doubleValue();
            // A mapped stat whose own total stays is still affected when its value uses another stat's
            // total (element haste adds the general haste), so it is listed when its value changes.
            // Stats the build does not use are left out, though their values can change too.
            if (now == null || next == null || !ownChange && !mapped.contains(stat.id())) {
                continue;
            }
            PreviewLine line = line(stat, player, PreviewTotals.of(stat.id(), current, proposed));
            if (!ownChange && (line.fallback() || line.preview().live() == line.preview().proposed())) {
                continue;
            }
            lines.add(line);
            debug.log("altar preview player=%s stat=%s mode=%s value=%s live=%s proposed=%s fallback=%s", name, stat.id(),
                    line.preview().mode(), line.preview().valueName(), line.preview().live(), line.preview().proposed(), line.fallback());
        }
        return Collections.unmodifiableList(lines);
    }

    /**
     * Every stat the server can show, in registration order, with its value under the applied
     * build, for the character sheet. Staged altar edits are not part of it.
     *
     * @param name the player's name, for the debug view
     */
    public List<PreviewLine> snapshot(EntityPlayerMP player, String name, Allocation applied) {
        List<String> enabled = enabledIds();
        Map<String, Double> current = ContributionTotals.of(applied, mappings, enabled);
        List<PreviewLine> lines = new ArrayList<PreviewLine>();
        int fallbacks = 0;
        for (Stat stat : stats) {
            if (enabled.contains(stat.id())) {
                PreviewLine line = line(stat, player, PreviewTotals.of(stat.id(), current, current));
                lines.add(line);
                fallbacks += line.fallback() ? 1 : 0;
            }
        }
        debug.log("sheet snapshot player=%s stats=%d fallback=%d", name, lines.size(), fallbacks);
        return Collections.unmodifiableList(lines);
    }

    /** True when the stat is registered and on for the session, so the sheet can show it. */
    public boolean available(String statId) {
        return enabledIds().contains(statId);
    }

    private List<String> enabledIds() {
        Set<String> off = disabled.get();
        List<String> enabled = new ArrayList<String>();
        for (Stat stat : stats) {
            if (!off.contains(stat.id())) {
                enabled.add(stat.id());
            }
        }
        return enabled;
    }

    private PreviewLine line(Stat stat, EntityPlayerMP player, PreviewTotals totals) {
        boolean higherIsBetter = true;
        StatPreview preview = null;
        try {
            higherIsBetter = stat.higherIsBetter();
            preview = stat.preview(player, totals);
        } catch (RuntimeException | LinkageError e) {
            if (warned.add(stat.id())) {
                warnings.accept("The altar preview of stat " + stat.id() + " failed with " + e
                        + "; the altar shows this mod's contribution to it instead. Later failures of this preview are not logged.");
            }
        }
        if (preview == null) {
            StatPreview contribution = StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, totals.currentTotal(), totals.proposedTotal());
            return new PreviewLine(stat.id(), stat.displayName(), contribution, higherIsBetter, true);
        }
        return new PreviewLine(stat.id(), stat.displayName(), preview, higherIsBetter, false);
    }
}
