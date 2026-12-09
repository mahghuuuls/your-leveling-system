package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** JAWMS's profile arithmetic, with the cases its documentation gives. */
class ManaPreviewTest {

    @Test
    void flatAddsFirstThenIncreasesAddUpAndReductionsMultiply() {
        // Base 100, food +20 flat, this mod +30 flat and +10 %, an item +15 %, a curse -20 %, another -50 %.
        double value = ManaPreview.value(100, Arrays.asList(
                new ManaPreview.Terms(20, 0, 0),
                new ManaPreview.Terms(30, 10, 0),
                new ManaPreview.Terms(0, 15, 20),
                new ManaPreview.Terms(0, 0, 50)));
        assertEquals(150 * 1.25 * 0.8 * 0.5, value, 1e-9);
    }

    @Test
    void aNegativeSubtotalOrAFullReductionGivesZero() {
        assertEquals(0, ManaPreview.value(10, Collections.singletonList(new ManaPreview.Terms(-20, 50, 0))), 1e-9);
        assertEquals(0, ManaPreview.value(10, Collections.singletonList(new ManaPreview.Terms(5, 0, 100))), 1e-9);
    }

    @Test
    void maximumManaIsRoundedDownAndAtLeastOne() {
        assertEquals(137, ManaPreview.maximumMana(137.9));
        assertEquals(1, ManaPreview.maximumMana(0));
        assertEquals(Integer.MAX_VALUE, ManaPreview.maximumMana(1e12));
    }

    @Test
    void replacingThisModsContributionChangesOnlyItsShare() {
        ManaPreview.Terms food = new ManaPreview.Terms(20, 0, 0);
        double live = ManaPreview.value(100, Arrays.asList(food, new ManaPreview.Terms(10, 0, 0)));
        double proposed = ManaPreview.value(100, Arrays.asList(food, new ManaPreview.Terms(15, 0, 0)));
        assertEquals(130, live, 1e-9);
        assertEquals(135, proposed, 1e-9);
    }

    @Test
    void thisModsRecordIsReplacedWhereItStandsAndOthersStay() {
        List<String> counted = ManaPreview.replaced(Arrays.asList(
                new ManaPreview.Source<String>(false, true, "food"),
                new ManaPreview.Source<String>(true, true, "ours now"),
                new ManaPreview.Source<String>(false, true, "ring")), "ours staged");
        assertEquals(Arrays.asList("food", "ours staged", "ring"), counted);
    }

    @Test
    void anEmptyOwnRecordIsReplacedButAnOwnRecordJawmsDoesNotCountIsLeftOut() {
        assertEquals(Arrays.asList("ours staged"), ManaPreview.replaced(Collections.singletonList(
                new ManaPreview.Source<String>(true, true, null)), "ours staged"));
        assertEquals(Collections.singletonList("food"), ManaPreview.replaced(Arrays.asList(
                new ManaPreview.Source<String>(false, true, "food"),
                new ManaPreview.Source<String>(true, false, null)), "ours staged"));
    }

    @Test
    void recordsJawmsDoesNotCountAreLeftOutAndAMissingOwnRecordIsAddedLast() {
        List<String> counted = ManaPreview.replaced(Arrays.asList(
                new ManaPreview.Source<String>(false, false, null),
                new ManaPreview.Source<String>(false, false, "rejected"),
                new ManaPreview.Source<String>(false, true, "food")), "ours staged");
        assertEquals(Arrays.asList("food", "ours staged"), counted);
    }

    @Test
    void appliedRecordsCountAndOnlyThisModsEmptyRecordAlsoCounts() {
        assertTrue(ManaPreview.counts(false, true, false));
        assertTrue(ManaPreview.counts(true, true, false));
        assertTrue(ManaPreview.counts(true, false, true));
        assertFalse(ManaPreview.counts(false, false, true));
        assertFalse(ManaPreview.counts(true, false, false));
    }

    @Test
    void onlyJawmsMessageBeforeAnyProfileIsTheNormalNoProfileState() {
        assertTrue(ManaPreview.isNoProfileYet("No authoritative JAWMS mana-profile evaluation has been accepted yet."));
        assertTrue(ManaPreview.isNoProfileYet("No authoritative JAWMS mana-profile evaluation has been accepted yet for the held profile."));
        assertFalse(ManaPreview.isNoProfileYet("JAWMS mana-profile explanations must be requested on the server thread."));
        assertFalse(ManaPreview.isNoProfileYet(null));
    }
}
