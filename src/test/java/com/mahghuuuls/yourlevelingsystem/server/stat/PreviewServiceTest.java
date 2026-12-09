package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.player.EntityPlayerMP;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The altar preview service with test stats; no player is needed because the stats do not read one. */
class PreviewServiceTest {

    private final List<String> warnings = new ArrayList<String>();
    private final Set<String> disabled = new HashSet<String>();
    private final List<String> debugLines = new ArrayList<String>();

    /** A stat whose whole value is 100 plus this mod's contribution, or one that fails. */
    private static final class TotalStat implements Stat {
        private final String id;
        private final boolean higherIsBetter;
        RuntimeException failure;
        /** Another stat whose total this stat's value also uses, like element haste uses the general haste. */
        String alsoUses;
        PreviewTotals seen;

        TotalStat(String id, boolean higherIsBetter) {
            this.id = id;
            this.higherIsBetter = higherIsBetter;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String displayName() {
            return "Total " + id;
        }

        @Override
        public StatKind kind() {
            return StatKind.SPENDABLE;
        }

        @Override
        public void apply(EntityPlayerMP player, double total) {
            throw new AssertionError("a preview must not apply");
        }

        @Override
        public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
            seen = totals;
            if (failure != null) {
                throw failure;
            }
            double otherNow = alsoUses == null ? 0 : totals.current(alsoUses);
            double otherNext = alsoUses == null ? 0 : totals.proposed(alsoUses);
            return StatPreview.of(PreviewMode.EXACT_TOTAL, 100 + totals.currentTotal() + otherNow, 100 + totals.proposedTotal() + otherNext);
        }

        @Override
        public boolean higherIsBetter() {
            return higherIsBetter;
        }
    }

    private static Allocation build(Object... idsAndPoints) {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < idsAndPoints.length; i += 2) {
            points.put((String) idsAndPoints[i], (Integer) idsAndPoints[i + 1]);
        }
        return Allocation.of(points);
    }

    private PreviewService service(List<Stat> stats, StatMapping... mappings) {
        return new PreviewService(Arrays.asList(mappings), stats, () -> disabled, new DebugLog(true, debugLines::add), warnings::add);
    }

    @Test
    void onlyStatsTheStagedBuildChangesAreShownWithLiveAndProposedValues() {
        TotalStat mana = new TotalStat("test:mana", true);
        TotalStat haste = new TotalStat("test:haste", true);
        PreviewService service = service(Arrays.<Stat>asList(mana, haste),
                new StatMapping("intellect", "test:mana", 5), new StatMapping("luck", "test:haste", 1));
        List<PreviewLine> lines = service.preview(null, "Alex", build("intellect", 1, "luck", 2), build("intellect", 3, "luck", 2));
        assertEquals(1, lines.size());
        PreviewLine line = lines.get(0);
        assertEquals("test:mana", line.statId());
        assertEquals("Total test:mana", line.displayName());
        assertEquals(StatPreview.of(PreviewMode.EXACT_TOTAL, 105, 115), line.preview());
        assertFalse(line.fallback());
        assertEquals(15, mana.seen.proposed("test:mana"), 1e-9);
        assertEquals(2, mana.seen.proposed("test:haste"), 1e-9);
        assertEquals(1, debugLines.size());
        assertTrue(debugLines.get(0).contains("altar preview player=Alex stat=test:mana mode=EXACT_TOTAL value= live=105.0 proposed=115.0 fallback=false"),
                debugLines.get(0));
    }

    @Test
    void noChangeGivesNoLines() {
        TotalStat mana = new TotalStat("test:mana", true);
        assertTrue(service(Collections.<Stat>singletonList(mana), new StatMapping("intellect", "test:mana", 5))
                .preview(null, "Alex", build("intellect", 1), build("intellect", 1)).isEmpty());
    }

    @Test
    void theDefaultPreviewIsTheContributionOnly() {
        FakeStat stamina = new FakeStat("test:stamina", StatKind.SPENDABLE);
        List<PreviewLine> lines = service(Collections.<Stat>singletonList(stamina), new StatMapping("luck", "test:stamina", 2))
                .preview(null, "Alex", build(), build("luck", 3));
        assertEquals(StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, 0, 6), lines.get(0).preview());
        assertFalse(lines.get(0).fallback());
        assertTrue(stamina.received.isEmpty());
    }

    @Test
    void aFailingPreviewFallsBackToTheContributionAndWarnsOnce() {
        TotalStat mana = new TotalStat("test:mana", true);
        mana.failure = new IllegalStateException("boom");
        PreviewService service = service(Collections.<Stat>singletonList(mana), new StatMapping("intellect", "test:mana", 5));
        PreviewLine line = service.preview(null, "Alex", build(), build("intellect", 1)).get(0);
        service.preview(null, "Alex", build(), build("intellect", 2));
        assertTrue(line.fallback());
        assertEquals(StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, 0, 5), line.preview());
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("test:mana") && warnings.get(0).contains("boom"), warnings.get(0));
    }

    @Test
    void aStatTurnedOffForTheSessionIsNotPreviewed() {
        TotalStat mana = new TotalStat("test:mana", true);
        disabled.add("test:mana");
        assertTrue(service(Collections.<Stat>singletonList(mana), new StatMapping("intellect", "test:mana", 5))
                .preview(null, "Alex", build(), build("intellect", 1)).isEmpty());
    }

    @Test
    void theDirectionComesFromTheStat() {
        TotalStat cooldown = new TotalStat("test:cooldown", false);
        PreviewLine line = service(Collections.<Stat>singletonList(cooldown), new StatMapping("luck", "test:cooldown", -1))
                .preview(null, "Alex", build(), build("luck", 2)).get(0);
        assertFalse(line.higherIsBetter());
        assertEquals(-2, line.preview().difference(), 1e-9);
    }

    @Test
    void aMappedStatWhoseValueUsesAChangedTotalIsListedAndAnUnmappedOneIsNot() {
        TotalStat general = new TotalStat("test:haste", true);
        TotalStat fire = new TotalStat("test:fire_haste", true);
        fire.alsoUses = "test:haste";
        TotalStat ice = new TotalStat("test:ice_haste", true);
        ice.alsoUses = "test:haste";
        TotalStat mana = new TotalStat("test:mana", true);
        List<PreviewLine> lines = service(Arrays.<Stat>asList(general, fire, ice, mana), new StatMapping("luck", "test:haste", 2),
                new StatMapping("strength", "test:fire_haste", 1), new StatMapping("intellect", "test:mana", 5))
                .preview(null, "Alex", build("strength", 1, "intellect", 1), build("luck", 1, "strength", 1, "intellect", 1));
        assertEquals(2, lines.size());
        assertEquals("test:haste", lines.get(0).statId());
        assertEquals("test:fire_haste", lines.get(1).statId());
        assertEquals(StatPreview.of(PreviewMode.EXACT_TOTAL, 101, 103), lines.get(1).preview());
    }

    @Test
    void aFailingPreviewOfAStatWhoseTotalStaysIsNotListed() {
        TotalStat general = new TotalStat("test:haste", true);
        TotalStat broken = new TotalStat("test:broken", true);
        broken.failure = new IllegalStateException("boom");
        List<PreviewLine> lines = service(Arrays.<Stat>asList(general, broken), new StatMapping("luck", "test:haste", 2),
                new StatMapping("strength", "test:broken", 1))
                .preview(null, "Alex", build("strength", 1), build("luck", 1, "strength", 1));
        assertEquals(1, lines.size());
        assertEquals("test:haste", lines.get(0).statId());
    }

    @Test
    void aFallbackLineKeepsTheStatsDirection() {
        TotalStat cooldown = new TotalStat("test:cooldown", false);
        cooldown.failure = new IllegalStateException("boom");
        PreviewLine line = service(Collections.<Stat>singletonList(cooldown), new StatMapping("luck", "test:cooldown", -1))
                .preview(null, "Alex", build(), build("luck", 2)).get(0);
        assertTrue(line.fallback());
        assertFalse(line.higherIsBetter());
    }

    @Test
    void theSheetSnapshotListsEveryShownStatWithItsAppliedValue() {
        TotalStat mana = new TotalStat("test:mana", true);
        TotalStat haste = new TotalStat("test:haste", true);
        TotalStat off = new TotalStat("test:off", true);
        disabled.add("test:off");
        PreviewService service = service(Arrays.<Stat>asList(mana, haste, off), new StatMapping("intellect", "test:mana", 5));
        List<PreviewLine> lines = service.snapshot(null, "Alex", build("intellect", 2));
        assertEquals(2, lines.size());
        assertEquals("test:mana", lines.get(0).statId());
        assertEquals(110, lines.get(0).preview().live(), 1e-9);
        assertEquals(110, lines.get(0).preview().proposed(), 1e-9);
        assertEquals("test:haste", lines.get(1).statId());
        assertEquals(100, lines.get(1).preview().live(), 1e-9);
        assertTrue(service.available("test:mana"));
        assertFalse(service.available("test:off"));
        assertFalse(service.available("test:unknown"));
        assertTrue(debugLines.get(debugLines.size() - 1).contains("sheet snapshot player=Alex stats=2 fallback=0"),
                debugLines.get(debugLines.size() - 1));
    }
}
