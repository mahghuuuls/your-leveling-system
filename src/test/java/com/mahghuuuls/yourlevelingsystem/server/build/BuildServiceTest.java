package com.mahghuuuls.yourlevelingsystem.server.build;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    private static final long COOLDOWN = 36000;
    private final List<String> debugLines = new ArrayList<String>();

    /** As {@link #service}, shared, with build slots turned off. */
    private BuildService serviceWithSlotsOff() {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1)).sharedProgression(true).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(COOLDOWN).buildSlots(false).build();
        return new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add);
    }

    /** Level 1 has 0 points; each level gives 1; 100 XP per level step. */
    private BuildService service(boolean shared) {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1)).sharedProgression(shared).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(COOLDOWN).build();
        return new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add);
    }

    /** The rules after a restart with a changed config: these attributes and this many XP per level. */
    private BuildService serviceWith(List<AttributeDefinition> attributes, long xpPerLevel) {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(xpPerLevel, 0, 1.0, 50, 0, 1)).sharedProgression(true).debugView(true)
                .attributes(attributes).respec(COOLDOWN).build();
        return new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add);
    }

    /** The rules after a restart: strength and luck, 100 XP per level, this many points per level. */
    private BuildService serviceWithPointsPerLevel(int pointsPerLevel) {
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, pointsPerLevel)).sharedProgression(true).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(COOLDOWN).build();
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
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("strength", 3)));
        assertEquals(build("strength", 3), data.player(ALEX).applied());
        assertEquals(Collections.singletonList(ALEX), synced);
        assertTrue(debugLines.get(0).contains("result=OK"), debugLines.get(0));
    }

    @Test
    void forgedBuildOverTheBudgetIsRefusedAndChangesNothing() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService service = service(true);
        spend(service, ALEX, build("strength", 1));
        synced.clear();
        assertEquals(BuildCheck.OVER_BUDGET, spend(service, ALEX, build("strength", 1, "luck", 3)));
        assertEquals(build("strength", 1), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void forgedBuildWithAnUnknownAttributeOrNoSuchSlotIsRefused() {
        data.addXp(data.sharedPool(), 500, null);
        BuildService service = service(true);
        spend(service, ALEX, build("strength", 2));
        synced.clear();
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, spend(service, ALEX, build("strength", 2, "mana", 1)));
        assertEquals(BuildCheck.NO_SUCH_SLOT, service.apply(ALEX, "Alex", 3, build("strength", 3), "switch"));
        assertEquals(BuildCheck.NO_SUCH_SLOT, service.apply(ALEX, "Alex", -1, build("strength", 3), "switch"));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void eachPlayerHasTheirOwnBuildFromTheSharedBudget() {
        data.addXp(data.sharedPool(), 200, null);
        BuildService service = service(true);
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("strength", 2)));
        assertEquals(BuildCheck.OK, spend(service, SAM, build("luck", 2)));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertEquals(build("luck", 2), data.player(SAM).applied());
    }

    @Test
    void individualBudgetComesFromThePlayersOwnPool() {
        data.addXp(data.player(ALEX).pool(), 100, null);
        BuildService service = service(false);
        assertEquals(1, service.budget(ALEX));
        assertEquals(0, service.budget(SAM));
        assertEquals(BuildCheck.OVER_BUDGET, spend(service, SAM, build("luck", 1)));
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("luck", 1)));
    }
    /** Spends into the selected slot, slot 1 unless a switch moved it. */
    private BuildCheck spend(BuildService service, UUID player, Allocation proposed) {
        return service.apply(player, player == ALEX ? "Alex" : "Sam", service.slots(player).selected(), proposed, "spend");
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
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("strength", 5)));
        long xp = service.poolXp(ALEX);
        int level = service.progress(ALEX).level();
        synced.clear();
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 0, Allocation.empty(), "reset"));
        assertEquals(Allocation.empty(), data.player(ALEX).applied());
        assertEquals(5, service.budget(ALEX));
        assertEquals(xp, service.poolXp(ALEX));
        assertEquals(level, service.progress(ALEX).level());
        assertEquals(Collections.singletonList(ALEX), synced);
    }

    @Test
    void applyingIntoAnotherSlotSavesItThereSelectsItAndKeepsTheFirst() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        synced.clear();
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 1, build("strength", 2, "luck", 3), "switch"));
        BuildSlots slots = service.slots(ALEX);
        assertEquals(1, slots.selected());
        assertEquals(build("strength", 2), slots.slot(0));
        assertEquals(build("strength", 2, "luck", 3), data.player(ALEX).applied());
        assertSame(RespecState.NONE, data.player(ALEX).respec(), "a switch that only adds points is no respec");
        assertEquals(Collections.singletonList(ALEX), synced);
    }

    @Test
    void withSlotsOffASwitchIsRefusedAndChangesNothing() {
        data.addXp(data.sharedPool(), 800, null);
        BuildService service = serviceWithSlotsOff();
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("strength", 2)));
        synced.clear();
        assertFalse(service.canStage(ALEX, 1));
        assertEquals(BuildCheck.NO_SUCH_SLOT, service.apply(ALEX, "Alex", 1, build("strength", 2, "luck", 1), "switch"));
        assertEquals(0, service.slots(ALEX).selected());
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertTrue(synced.isEmpty());
    }

    @Test
    void withSlotsOffPointsAndAResetStillApply() {
        data.addXp(data.sharedPool(), 800, null);
        BuildService service = serviceWithSlotsOff();
        assertTrue(service.canStage(ALEX, 0));
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("strength", 3)));
        assertEquals(BuildCheck.OK, spend(service, ALEX, build()));
        assertEquals(build(), data.player(ALEX).applied());
    }

    @Test
    void withSlotsOffAPlayerOnTheThirdSlotKeepsApplyingThereAndTheOtherSlotsAreKept() {
        BuildService on = serviceWithBudget8();
        spend(on, ALEX, build("strength", 2));
        on.apply(ALEX, "Alex", 2, build("luck", 3), "switch");
        BuildService off = serviceWithSlotsOff();
        assertTrue(off.canStage(ALEX, 2));
        assertFalse(off.canStage(ALEX, 0));
        assertEquals(BuildCheck.OK, spend(off, ALEX, build("luck", 4)));
        assertEquals(2, off.slots(ALEX).selected());
        assertEquals(build("luck", 4), off.slots(ALEX).slot(2));
        assertEquals(build("strength", 2), off.slots(ALEX).slot(0));
    }

    @Test
    void aSavedSlotIsUnchangedByLaterSpendingInAnotherSlot() {
        BuildService service = serviceWithBudget8();
        service.apply(ALEX, "Alex", 1, build("luck", 3), "switch");
        service.apply(ALEX, "Alex", 0, build("luck", 3), "switch");
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("luck", 3, "strength", 2)));
        assertEquals(build("luck", 3), service.slots(ALEX).slot(1));
        assertEquals(build("luck", 3, "strength", 2), service.slots(ALEX).slot(0));
    }

    @Test
    void aSlotOfFivePointsWithABudgetOfEightLeavesThreeUnspent() {
        BuildService service = serviceWithBudget8();
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 2, build("strength", 5), "switch"));
        assertEquals(3, service.budget(ALEX) - data.player(ALEX).applied().total());
    }

    @Test
    void aSlotNamingARemovedAttributeIsRefusedAndNothingChanges() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        synced.clear();
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, service.apply(ALEX, "Alex", 1, build("dexterity", 2), "switch"));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertEquals(0, service.slots(ALEX).selected());
        assertEquals(RespecState.NONE, data.player(ALEX).respec());
        assertTrue(synced.isEmpty());
    }

    @Test
    void aSlotOverTheBudgetIsRefused() {
        BuildService service = serviceWithBudget8();
        assertEquals(BuildCheck.OVER_BUDGET, service.apply(ALEX, "Alex", 1, build("strength", 9), "switch"));
        assertEquals(RespecState.NONE, data.player(ALEX).respec());
        assertEquals(0, service.slots(ALEX).selected());
    }

    @Test
    void aSwitchThatLowersAnAttributeIsARespecAndStartsTheFullCooldown() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        service.apply(ALEX, "Alex", 1, build("luck", 4), "switch");
        assertEquals(COOLDOWN, service.respec(ALEX).cooldownTicksLeft(service.clock()));
        advance(50);
        assertEquals(COOLDOWN - 50, service.respec(ALEX).cooldownTicksLeft(service.clock()));
    }

    @Test
    void duringTheCooldownAFurtherRespecIsRefusedAndChangesNothing() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 1, build("luck", 2), "switch"));
        RespecState cooldown = data.player(ALEX).respec();
        advance(10);
        synced.clear();
        assertEquals(BuildCheck.COOLDOWN, service.apply(ALEX, "Alex", 0, build("strength", 2), "switch"));
        assertEquals(BuildCheck.COOLDOWN, service.apply(ALEX, "Alex", 1, Allocation.empty(), "reset"));
        assertEquals(build("luck", 2), data.player(ALEX).applied());
        assertEquals(cooldown, data.player(ALEX).respec(), "the cooldown keeps its end");
        assertTrue(synced.isEmpty());
    }

    @Test
    void aNewPointCanBeSpentDuringACooldownAndASwitchThatOnlyAddsIsAllowed() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 1, build("luck", 2), "switch"));
        assertNotEquals(RespecState.NONE, data.player(ALEX).respec());
        assertEquals(BuildCheck.OK, spend(service, ALEX, build("luck", 3)));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 2, build("luck", 3, "strength", 1), "switch"));
        assertEquals(2, service.slots(ALEX).selected());
    }

    @Test
    void afterTheCooldownARespecIsAllowedAgain() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        service.apply(ALEX, "Alex", 1, build("luck", 2), "switch");
        advance(COOLDOWN);
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 0, build("strength", 2), "switch"));
    }

    @Test
    void withNoCooldownConfiguredARespecCanFollowAtOnce() {
        data.addXp(data.sharedPool(), 800, null);
        RuleSet rules = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1)).sharedProgression(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(0).build();
        BuildService service = new BuildService(rules, data, new DebugLog(true, debugLines::add), synced::add);
        spend(service, ALEX, build("strength", 2));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 0, Allocation.empty(), "reset"));
        assertSame(RespecState.NONE, data.player(ALEX).respec());
        spend(service, ALEX, build("strength", 2));
        assertEquals(BuildCheck.OK, service.apply(ALEX, "Alex", 1, build("luck", 2), "switch"));
    }

    @Test
    void eachPlayersTimersArePlayerOwn() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        service.apply(ALEX, "Alex", 1, build("luck", 2), "switch");
        assertEquals(RespecState.NONE, service.respec(SAM));
        spend(service, SAM, build("strength", 2));
        assertEquals(BuildCheck.OK, service.apply(SAM, "Sam", 1, build("luck", 2), "switch"));
    }

    @Test
    void applyDebugLinesNameTheKindSlotRespecResultAndTimers() {
        BuildService service = serviceWithBudget8();
        spend(service, ALEX, build("strength", 2));
        service.apply(ALEX, "Alex", 1, build("luck", 2), "switch");
        String line = debugLines.get(debugLines.size() - 1);
        assertTrue(line.startsWith("[debug view] build apply player=Alex kind=switch slot=2 respec=true result=OK"), line);
        assertTrue(line.contains("cooldownLeft=" + COOLDOWN), line);
    }

    @Test
    void threePointsInARemovedAttributeAreUnspentAfterARestartAndTheLogWarns() {
        data.addXp(data.sharedPool(), 600, null);
        spend(service(true), ALEX, build("strength", 2, "luck", 3));
        BuildService restarted = serviceWith(Collections.singletonList(new AttributeDefinition("strength", "Strength", "")), 100);
        List<String> warnings = new ArrayList<String>();
        assertEquals(1, restarted.reconcileAll(uuid -> "Alex", warnings::add));
        assertEquals(build("strength", 2), data.player(ALEX).applied());
        assertEquals(6, restarted.budget(ALEX));
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("Alex") && warnings.get(0).contains("3 points in the removed attribute 'luck'"), warnings.get(0));
        assertFalse(restarted.takeResetNotice(ALEX));
        assertEquals(RespecState.NONE, data.player(ALEX).respec());
    }

    @Test
    void aRemovedAttributeIsDroppedFromTheOtherSlotsTooWithAWarning() {
        data.addXp(data.sharedPool(), 600, null);
        BuildService service = service(true);
        spend(service, ALEX, build("strength", 2, "luck", 3));
        service.apply(ALEX, "Alex", 1, build("luck", 3), "switch");
        BuildService restarted = serviceWith(Collections.singletonList(new AttributeDefinition("strength", "Strength", "")), 100);
        List<String> warnings = new ArrayList<String>();
        assertEquals(1, restarted.reconcileAll(uuid -> "Alex", warnings::add));
        assertEquals(Allocation.empty(), data.player(ALEX).applied());
        assertEquals(build("strength", 2), restarted.slots(ALEX).slot(0));
        assertEquals(1, restarted.slots(ALEX).selected());
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("dropped from build slot 1"), warnings.get(0));
        assertTrue(warnings.get(1).contains("3 points in the removed attribute 'luck' are now unspent"), warnings.get(1));
    }

    @Test
    void loweringPointsPerLevelBelowTheSpendingResetsTheWholeBuildWithNoTimer() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService before = serviceWithPointsPerLevel(2);
        assertEquals(BuildCheck.OK, spend(before, ALEX, build("strength", 6)));
        BuildService restarted = serviceWithPointsPerLevel(1);
        List<String> warnings = new ArrayList<String>();
        assertEquals(1, restarted.reconcileAll(uuid -> null, warnings::add));
        assertEquals(Allocation.empty(), data.player(ALEX).applied());
        assertEquals(RespecState.NONE, data.player(ALEX).respec());
        assertTrue(warnings.get(0).contains("budget of 3") && warnings.get(0).contains(ALEX.toString()), warnings.get(0));
        assertTrue(data.player(ALEX).resetNoticePending());
    }

    @Test
    void aPlayerWhoseBuildWasResetIsToldOnceAtTheNextLogin() {
        data.addXp(data.sharedPool(), 300, null);
        spend(serviceWithPointsPerLevel(2), ALEX, build("strength", 6));
        BuildService restarted = serviceWithPointsPerLevel(1);
        restarted.reconcileAll(uuid -> null, line -> { });
        assertTrue(restarted.takeResetNotice(ALEX));
        assertFalse(restarted.takeResetNotice(ALEX));
        assertFalse(restarted.takeResetNotice(SAM));
    }

    @Test
    void aRestartWithTheSameConfigChangesNoBuild() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService service = service(true);
        spend(service, ALEX, build("strength", 1, "luck", 2));
        List<String> warnings = new ArrayList<String>();
        assertEquals(0, service(true).reconcileAll(uuid -> "Alex", warnings::add));
        assertTrue(warnings.isEmpty());
        assertEquals(build("strength", 1, "luck", 2), data.player(ALEX).applied());
    }

    @Test
    void aResetByTheConfigKeepsTheOtherSlotsAndARunningCooldownAndStartsNoTimer() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService before = serviceWithPointsPerLevel(2);
        spend(before, ALEX, build("strength", 2));
        before.apply(ALEX, "Alex", 1, build("luck", 6), "switch");
        RespecState cooldown = data.player(ALEX).respec();
        BuildService restarted = serviceWithPointsPerLevel(1);
        restarted.reconcileAll(uuid -> null, line -> { });
        assertEquals(Allocation.empty(), data.player(ALEX).applied());
        assertEquals(build("strength", 2), restarted.slots(ALEX).slot(0));
        assertEquals(cooldown, data.player(ALEX).respec());
    }

    @Test
    void anotherSlotOverTheNewBudgetKeepsItsPointsAndSetsNoNotice() {
        data.addXp(data.sharedPool(), 300, null);
        BuildService before = serviceWithPointsPerLevel(2);
        spend(before, ALEX, build("strength", 6));
        before.apply(ALEX, "Alex", 1, build("strength", 1), "switch");
        BuildService restarted = serviceWithPointsPerLevel(1);
        assertEquals(0, restarted.reconcileAll(uuid -> null, line -> { }));
        assertEquals(build("strength", 6), restarted.slots(ALEX).slot(0));
        assertEquals(build("strength", 1), data.player(ALEX).applied());
        assertFalse(data.player(ALEX).resetNoticePending());
    }

    @Test
    void eachChangedBuildGetsOneDebugLine() {
        data.addXp(data.sharedPool(), 300, null);
        spend(serviceWithPointsPerLevel(2), ALEX, build("strength", 6));
        debugLines.clear();
        serviceWithPointsPerLevel(1).reconcileAll(uuid -> "Alex", line -> { });
        assertEquals(1, debugLines.size());
        assertTrue(debugLines.get(0).startsWith("[debug view] build reconcile player=Alex slot=1 before={strength=6} after={}"), debugLines.get(0));
        assertTrue(debugLines.get(0).contains("reset=true budget=3"), debugLines.get(0));
    }

    @Test
    void inIndividualModeEachPlayersOwnBudgetDecidesTheReset() {
        data.addXp(data.player(ALEX).pool(), 300, null);
        data.addXp(data.player(SAM).pool(), 100, null);
        RuleSet before = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 2)).sharedProgression(false).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(COOLDOWN).build();
        BuildService first = new BuildService(before, data, new DebugLog(true, debugLines::add), synced::add);
        assertEquals(BuildCheck.OK, spend(first, ALEX, build("strength", 3)));
        assertEquals(BuildCheck.OK, spend(first, SAM, build("luck", 2)));
        RuleSet after = RuleSet.builder(ProgressionRules.formula(100, 0, 1.0, 50, 0, 1)).sharedProgression(false).debugView(true)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", ""), new AttributeDefinition("luck", "Luck", "")))
                .respec(COOLDOWN).build();
        BuildService restarted = new BuildService(after, data, new DebugLog(true, debugLines::add), synced::add);
        assertEquals(1, restarted.reconcileAll(uuid -> null, line -> { }));
        assertEquals(build("strength", 3), data.player(ALEX).applied());
        assertEquals(Allocation.empty(), data.player(SAM).applied());
        assertFalse(restarted.takeResetNotice(ALEX));
        assertTrue(restarted.takeResetNotice(SAM));
    }

}
