package com.mahghuuuls.yourlevelingsystem.server.build;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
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
    private final List<UUID> presetsSynced = new ArrayList<UUID>();
    private static final long TRIAL = 12000;
    private static final long COOLDOWN = 36000;
    private final List<String> debugLines = new ArrayList<String>();

    /** Level 1 has 0 points; each level gives 1; 100 XP per level step. */
    private BuildService service(boolean shared) {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1)).sharedProgression(shared).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(TRIAL, COOLDOWN, 10).build();
        return new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add, presetsSynced::add);
    }

    /** The rules after a restart with a changed config: these attributes and this many XP per level. */
    private BuildService serviceWith(List<AttributeDefinition> attributes, long xpPerLevel) {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(xpPerLevel, 0, 1.0, 50, 0, 1)).sharedProgression(true).debugView(true)
                .attributes(attributes).respec(TRIAL, COOLDOWN, 10).build();
        return new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add, presetsSynced::add);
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
    private void advance(long ticks) {
        for (long i = 0; i < ticks; i++) {
            data.advanceClock();
        }
    }

    /** Level 1 + 8 levels with 100 XP each: a budget of 8. */
    private BuildService serviceWithBudget8() {
        data.addXp(data.sharedPool(), 800, null);
        return service(true);
    }

    @Test
    void aResetOfFiveSpentPointsLeavesFiveUnspentAndKeepsXpAndLevel() {
        data.addXp(data.sharedPool(), 500, null);
        BuildService service = service(true);
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", build("strength", 5)));
        long xp = service.poolXp(ALEX);
        int level = service.progress(ALEX).level();
        synced.clear();
        assertEquals(BuildCheck.OK, service.applyRespec(ALEX, "Alex", Allocation.empty(), "reset"));
        assertEquals(Allocation.empty(), data.player(ALEX).applied());
        assertEquals(5, service.budget(ALEX));
        assertEquals(xp, service.poolXp(ALEX));
        assertEquals(level, service.progress(ALEX).level());
        assertEquals(Collections.singletonList(ALEX), synced);
    }

    @Test
    void anEleventhPresetIsRefusedWithALimitOfTen() {
        BuildService service = serviceWithBudget8();
        for (int i = 1; i <= 10; i++) {
            assertEquals(BuildCheck.OK, service.savePreset(ALEX, "Alex", "Build " + i));
        }
        assertEquals(BuildCheck.PRESET_LIMIT, service.savePreset(ALEX, "Alex", "Build 11"));
        assertEquals(10, service.presets(ALEX).size());
        assertEquals(10, presetsSynced.size());
        assertTrue(synced.isEmpty(), "presets never change the applied build");
    }

    @Test
    void aSavedDexterityPresetIsUnchangedByLaterStrengthSpending() {
        BuildService service = serviceWithBudget8();
        service.applyRespec(ALEX, "Alex", build("luck", 3), "preset");
        assertEquals(BuildCheck.OK, service.savePreset(ALEX, "Alex", "Dexterity"));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", build("luck", 3, "strength", 2)));
        assertEquals(build("luck", 3), service.preset(ALEX, "Dexterity").points());
        assertEquals(build("luck", 3, "strength", 2), data.player(ALEX).applied());
    }

    @Test
    void loadingAPresetOfFivePointsWithABudgetOfEightLeavesThreeUnspent() {
        BuildService service = serviceWithBudget8();
        assertEquals(BuildCheck.OK, service.applyRespec(ALEX, "Alex", build("strength", 5), "preset"));
        assertEquals(3, service.budget(ALEX) - data.player(ALEX).applied().total());
    }

    @Test
    void aPresetNamingARemovedAttributeIsRefusedAndNothingChanges() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 2));
        synced.clear();
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, service.applyRespec(ALEX, "Alex", build("dexterity", 2), "preset"));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertEquals(RespecState.NONE, data.player(ALEX).respec());
        assertTrue(synced.isEmpty());
    }

    @Test
    void aRespecOverTheBudgetIsRefused() {
        BuildService service = serviceWithBudget8();
        assertEquals(BuildCheck.OVER_BUDGET, service.applyRespec(ALEX, "Alex", build("strength", 9), "preset"));
        assertEquals(RespecState.NONE, data.player(ALEX).respec());
    }

    @Test
    void anAppliedPresetLoadStartsATrialWithTheFullLength() {
        BuildService service = serviceWithBudget8();
        advance(100);
        service.applyRespec(ALEX, "Alex", build("luck", 4), "preset");
        RespecState state = service.respec(ALEX);
        assertEquals(TRIAL, state.trialTicksLeft(service.clock()));
        advance(50);
        // Opening or closing an altar calls nothing here; only the clock moves the time left.
        assertEquals(TRIAL - 50, service.respec(ALEX).trialTicksLeft(service.clock()));
    }

    @Test
    void undoReturnsTheExactUnsavedStrengthBuild() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 4, "luck", 1));
        service.applyRespec(ALEX, "Alex", build("luck", 5), "preset");
        synced.clear();
        assertEquals(BuildCheck.OK, service.undo(ALEX, "Alex"));
        assertEquals(build("strength", 4, "luck", 1), data.player(ALEX).applied());
        assertEquals(Collections.singletonList(ALEX), synced);
    }

    @Test
    void aLevelGainedDuringTheTrialStaysAfterUndoAndItsPointIsUnspent() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 8));
        service.applyRespec(ALEX, "Alex", build("luck", 8), "preset");
        data.addXp(data.sharedPool(), 100, null);
        assertEquals(10, service.progress(ALEX).level());
        service.undo(ALEX, "Alex");
        assertEquals(10, service.progress(ALEX).level());
        assertEquals(build("strength", 8), data.player(ALEX).applied());
        assertEquals(1, service.budget(ALEX) - data.player(ALEX).applied().total());
    }

    @Test
    void undoStartsTheCooldownAndALaterPresetLoadIsRefused() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 2));
        service.applyRespec(ALEX, "Alex", build("luck", 2), "preset");
        service.undo(ALEX, "Alex");
        assertEquals(COOLDOWN, service.respec(ALEX).cooldownTicksLeft(service.clock()));
        // The service has no altar: a request from any altar is refused the same way.
        assertEquals(BuildCheck.COOLDOWN, service.applyRespec(ALEX, "Alex", build("luck", 2), "preset"));
        assertEquals(BuildCheck.COOLDOWN, service.applyRespec(ALEX, "Alex", Allocation.empty(), "reset"));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
    }

    @Test
    void aTrialThatRunsOutKeepsTheBuildOffersNoUndoAndShowsTheCooldown() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 2));
        service.applyRespec(ALEX, "Alex", build("luck", 2), "preset");
        advance(TRIAL);
        assertEquals(BuildCheck.NO_TRIAL, service.undo(ALEX, "Alex"));
        assertEquals(build("luck", 2), data.player(ALEX).applied());
        assertEquals(COOLDOWN, service.respec(ALEX).cooldownTicksLeft(service.clock()));
    }

    @Test
    void loadingTwoPresetsInOneTrialKeepsItsTimeAndUndoReturnsTheFirstBuild() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 3));
        service.applyRespec(ALEX, "Alex", build("luck", 3), "preset");
        advance(1000);
        assertEquals(BuildCheck.OK, service.applyRespec(ALEX, "Alex", build("luck", 1, "strength", 1), "preset"));
        assertEquals(TRIAL - 1000, service.respec(ALEX).trialTicksLeft(service.clock()));
        service.undo(ALEX, "Alex");
        assertEquals(build("strength", 3), data.player(ALEX).applied());
    }

    @Test
    void aNewPointCanBeSpentDuringACooldown() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 2));
        service.applyRespec(ALEX, "Alex", build("luck", 2), "preset");
        service.undo(ALEX, "Alex");
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", build("strength", 3)));
    }

    @Test
    void undoWithoutATrialIsRefusedAndChangesNothing() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 2));
        synced.clear();
        assertEquals(BuildCheck.NO_TRIAL, service.undo(ALEX, "Alex"));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void undoToABuildWithAnAttributeRemovedByARestartIsRefusedAndChangesNothing() {
        BuildService before = serviceWithBudget8();
        before.apply(ALEX, "Alex", build("strength", 2, "luck", 1));
        assertEquals(BuildCheck.OK, before.applyRespec(ALEX, "Alex", build("strength", 3), "reset"));
        RespecState trial = data.player(ALEX).respec();
        synced.clear();

        BuildService after = serviceWith(Collections.singletonList(new AttributeDefinition("strength", "Strength", "")), 100);

        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, after.undo(ALEX, "Alex"));
        assertEquals(build("strength", 3), data.player(ALEX).applied());
        assertEquals(trial, data.player(ALEX).respec(), "the trial goes on");
        assertTrue(synced.isEmpty());
    }

    @Test
    void undoToABuildOverTheBudgetAfterARestartIsRefusedAndChangesNothing() {
        BuildService before = serviceWithBudget8();
        before.apply(ALEX, "Alex", build("strength", 8));
        assertEquals(BuildCheck.OK, before.applyRespec(ALEX, "Alex", build("luck", 2), "reset"));
        synced.clear();

        // 200 XP per level: the same 800 XP give a budget of 4.
        BuildService after = serviceWith(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")), 200);

        assertEquals(4, after.budget(ALEX));
        assertEquals(BuildCheck.OVER_BUDGET, after.undo(ALEX, "Alex"));
        assertEquals(build("luck", 2), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void eachPlayersTimersArePlayerOwn() {
        BuildService service = serviceWithBudget8();
        service.applyRespec(ALEX, "Alex", build("luck", 2), "preset");
        assertEquals(RespecState.NONE, service.respec(SAM));
        assertEquals(BuildCheck.OK, service.applyRespec(SAM, "Sam", build("strength", 2), "preset"));
    }

    @Test
    void presetRenameOverwriteAndDeleteNeverChangeTheAppliedBuild() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", build("strength", 2));
        service.savePreset(ALEX, "Alex", "Main");
        service.apply(ALEX, "Alex", build("strength", 3));
        assertEquals(BuildCheck.OK, service.overwritePreset(ALEX, "Alex", "main"));
        assertEquals(build("strength", 3), service.preset(ALEX, "Main").points());
        assertEquals(BuildCheck.OK, service.renamePreset(ALEX, "Alex", "Main", "Tank"));
        assertEquals(BuildCheck.OK, service.deletePreset(ALEX, "Alex", "Tank"));
        assertEquals(0, service.presets(ALEX).size());
        assertEquals(build("strength", 3), data.player(ALEX).applied());
        assertEquals(BuildCheck.PRESET_NOT_FOUND, service.deletePreset(ALEX, "Alex", "Tank"));
    }

    @Test
    void respecDebugLinesNameTheKindResultAndTimers() {
        BuildService service = serviceWithBudget8();
        service.applyRespec(ALEX, "Alex", build("luck", 2), "preset 'Dex'");
        String line = debugLines.get(debugLines.size() - 1);
        assertTrue(line.startsWith("[debug view] build respec player=Alex kind=preset 'Dex' result=OK"), line);
        assertTrue(line.contains("trialLeft=" + TRIAL), line);
    }

    @Test
    void afterEveryTimerEndsTheDebugLineNamesNoOldUndoTarget() {
        BuildService service = serviceWithBudget8();
        service.applyRespec(ALEX, "Alex", build("luck", 2), "reset");
        advance(TRIAL + COOLDOWN);
        assertEquals(BuildCheck.OVER_BUDGET, service.applyRespec(ALEX, "Alex", build("luck", 9), "reset"));
        String line = debugLines.get(debugLines.size() - 1);
        assertTrue(line.endsWith("undo=null"), line);
    }
}
