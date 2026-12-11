package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnspentSignTest {

    /** Level 3 with 1 point per level: a budget of 2. */
    private static PlayerStateMessage state(int spentInStrength) {
        ProgressionRules rules = ProgressionRules.explicit(new long[] {100, 100, 100}, 3, 0, 1);
        Allocation applied = spentInStrength == 0 ? Allocation.empty() : Allocation.of(Collections.singletonMap("strength", spentInStrength));
        return new PlayerStateMessage(rules.progress(200), BuildSlots.empty().withApplied(0, applied), Favorites.none(), 0);
    }

    @Test
    void oneUnspentPointShowsTheSignAndSpendingItHidesIt() {
        PlayerStateMessage oneLeft = state(1);
        assertEquals(1, oneLeft.unspent());
        assertTrue(UnspentSign.shows(true, oneLeft));
        assertEquals(UnspentSign.ONE, UnspentSign.key(oneLeft.unspent()));
        assertFalse(UnspentSign.shows(true, state(2)));
    }

    @Test
    void theSignMovesBelowBossBarsOnlyWhenItWouldReachThem() {
        assertEquals(2, UnspentSign.top(2, 92, Integer.MAX_VALUE, 0), "no boss bar");
        assertEquals(2, UnspentSign.top(2, 92, 122, 17), "a wide screen keeps the sign in the corner");
        assertEquals(19, UnspentSign.top(2, 92, 69, 17), "one bar on a 320-wide screen");
        assertEquals(19, UnspentSign.top(2, 92, 93, 17), "closer than the gap");
        assertEquals(2, UnspentSign.top(2, 92, 94, 17));
        assertEquals(38, UnspentSign.top(2, 92, 69, 36), "two bars");
    }

    @Test
    void theSettingOffOrNoStateYetNeverShowsTheSign() {
        assertFalse(UnspentSign.shows(false, state(0)));
        assertFalse(UnspentSign.shows(true, null));
        assertEquals(UnspentSign.MANY, UnspentSign.key(2));
    }

    @Test
    void aBossNameWiderThanItsBarSetsTheLeftEdge() {
        // 320-wide screen: the 182-pixel bar starts at 69.
        assertEquals(69, UnspentSign.bossLeft(69, 320, 100), "a short name stays inside the bar");
        assertEquals(60, UnspentSign.bossLeft(69, 320, 200), "a 200-pixel name reaches past the bar");
        assertEquals(19, UnspentSign.top(2, 92, UnspentSign.bossLeft(150, 427, 300), 17), "a wide name moves the sign below the bar");
    }
}
