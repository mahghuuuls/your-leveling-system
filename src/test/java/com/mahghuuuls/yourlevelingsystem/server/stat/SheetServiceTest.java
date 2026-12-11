package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.network.StatSnapshotMessage;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.player.EntityPlayerMP;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SheetServiceTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    private final YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
    private final Set<String> disabled = new HashSet<String>();
    private final List<UUID> answered = new ArrayList<UUID>();
    private final List<UUID> stateSent = new ArrayList<UUID>();
    private final List<String> debugLines = new ArrayList<String>();
    private final AtomicLong clock = new AtomicLong(1000);
    private BuildService builds;

    /** A stat whose value is 100 plus this mod's contribution. */
    private static final class TotalStat implements Stat {
        private final String id;

        TotalStat(String id) {
            this.id = id;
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
            throw new AssertionError("the sheet must not apply");
        }

        @Override
        public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
            return StatPreview.of(PreviewMode.EXACT_TOTAL, 100 + totals.currentTotal(), 100 + totals.proposedTotal());
        }

        @Override
        public boolean higherIsBetter() {
            return true;
        }
    }

    /** Level 1 has 0 points; each level gives 1; strength adds 5 to test:mana for each point. */
    private SheetService service() {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1)).sharedProgression(true).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", "Hits harder"),
                        new AttributeDefinition("luck", "Luck", "")))
                .respec(0).build();
        DebugLog debug = new DebugLog(true, debugLines::add);
        builds = new BuildService(rules, data, debug, uuid -> { }, stateSent::add);
        PreviewService previews = new PreviewService(Collections.singletonList(new StatMapping("strength", "test:mana", 5)),
                Arrays.<Stat>asList(new TotalStat("test:mana"), new TotalStat("test:off")), () -> disabled, debug, warning -> { });
        return new SheetService(builds, previews, clock::get, debug, (sheets, player) -> answered.add(player));
    }

    @Test
    void aSecondRequestInsideTheWindowIsAnsweredWhenItEnds() {
        SheetService sheets = service();
        sheets.open(ALEX, "Alex");
        assertEquals(Arrays.asList(ALEX), answered);
        clock.addAndGet(3);
        sheets.open(ALEX, "Alex");
        assertTrue(debugLines.get(debugLines.size() - 1).contains("sheet request player=Alex answer=deferred"),
                debugLines.get(debugLines.size() - 1));
        clock.addAndGet(6);
        sheets.tick();
        assertEquals(1, answered.size());
        clock.addAndGet(1);
        sheets.tick();
        assertEquals(Arrays.asList(ALEX, ALEX), answered);
        clock.addAndGet(20);
        sheets.tick();
        assertEquals(2, answered.size());
    }

    @Test
    void onlyAStatTheServerCanShowIsPinnedButAPinnedOneCanAlwaysBeUnpinned() {
        SheetService sheets = service();
        disabled.add("test:off");
        assertFalse(sheets.toggleFavorite(ALEX, "Alex", "test:unknown"));
        assertFalse(sheets.toggleFavorite(ALEX, "Alex", "test:off"));
        assertEquals(0, builds.favorites(ALEX).size());
        assertTrue(stateSent.isEmpty());
        assertTrue(sheets.toggleFavorite(ALEX, "Alex", "test:mana"));
        assertEquals(Arrays.asList("test:mana"), builds.favorites(ALEX).asList());
        disabled.add("test:mana");
        assertTrue(sheets.toggleFavorite(ALEX, "Alex", "test:mana"));
        assertEquals(0, builds.favorites(ALEX).size());
    }

    @Test
    void theSnapshotHasTheAppliedPointsOfEveryAttributeAndTheShownStats() {
        SheetService sheets = service();
        disabled.add("test:off");
        data.addXp(data.sharedPool(), 300, null);
        builds.apply(ALEX, "Alex", 0, Allocation.of(Collections.singletonMap("strength", 2)), "spend");
        StatSnapshotMessage snapshot = sheets.snapshot(null, ALEX, "Alex");
        assertEquals(2, snapshot.attributes().size());
        assertEquals("strength", snapshot.attributes().get(0).id());
        assertEquals("Hits harder", snapshot.attributes().get(0).description());
        assertEquals(2, snapshot.attributes().get(0).points());
        assertEquals(0, snapshot.attributes().get(1).points());
        assertEquals(1, snapshot.stats().size());
        assertEquals("test:mana", snapshot.stats().get(0).id());
        assertEquals(110, snapshot.stats().get(0).value(), 1e-9);
    }
}
