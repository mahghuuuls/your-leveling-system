package com.mahghuuuls.yourlevelingsystem.server.build;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the production apply path against real saved data with forged proposals, as a modified
 * client could send them; the client sync is replaced by a list.
 */
class BuildServiceTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID SAM = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private final YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
    private final List<UUID> synced = new ArrayList<UUID>();
    private final List<String> debugLines = new ArrayList<String>();

    /** Level 1 has 0 points; each level gives 1; 100 XP per level step. */
    private BuildService service(boolean shared) {
        RuleSet rules = new RuleSet(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1), shared, true, Arrays.asList(
                new AttributeDefinition("strength", "Strength", ""),
                new AttributeDefinition("luck", "Luck", "")), WeaponRules.none());
        return new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add);
    }

    private static Allocation build(Object... idsAndPoints) {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < idsAndPoints.length; i += 2) {
            points.put((String) idsAndPoints[i], (Integer) idsAndPoints[i + 1]);
        }
        return Allocation.of(points);
    }

    @Test
    void threeUnspentPointsStagedInStrengthApplyAndLeaveNoneUnspent() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService service = service(true);
        assertEquals(3, service.budget(ALEX));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", build("strength", 3)));
        assertEquals(build("strength", 3), data.player(ALEX).applied());
        assertEquals(Collections.singletonList(ALEX), synced);
        assertTrue(debugLines.get(0).contains("result=OK"), debugLines.get(0));
    }

    @Test
    void forgedBuildOverTheBudgetIsRefusedAndChangesNothing() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService service = service(true);
        service.apply(ALEX, "Alex", build("strength", 1));
        synced.clear();
        assertEquals(BuildCheck.OVER_BUDGET, service.apply(ALEX, "Alex", build("strength", 1, "luck", 3)));
        assertEquals(build("strength", 1), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void forgedBuildThatLowersAppliedPointsOrUsesAnUnknownAttributeIsRefused() {
        data.addXp(data.sharedPool(), 500, null);
        BuildService service = service(true);
        service.apply(ALEX, "Alex", build("strength", 2));
        synced.clear();
        assertEquals(BuildCheck.REMOVES_APPLIED_POINTS, service.apply(ALEX, "Alex", build("luck", 2)));
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, service.apply(ALEX, "Alex", build("strength", 2, "mana", 1)));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void eachPlayerHasTheirOwnBuildFromTheSharedBudget() {
        data.addXp(data.sharedPool(), 200, null);
        BuildService service = service(true);
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", build("strength", 2)));
        assertEquals(BuildCheck.OK, service.apply(SAM, "Sam", build("luck", 2)));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertEquals(build("luck", 2), data.player(SAM).applied());
    }

    @Test
    void individualBudgetComesFromThePlayersOwnPool() {
        data.addXp(data.player(ALEX).pool(), 100, null);
        BuildService service = service(false);
        assertEquals(1, service.budget(ALEX));
        assertEquals(0, service.budget(SAM));
        assertEquals(BuildCheck.OVER_BUDGET, service.apply(SAM, "Sam", build("luck", 1)));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", build("luck", 1)));
    }
}
